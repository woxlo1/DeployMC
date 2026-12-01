package io.github.woxlo1.deploymc.tests.staging;

import io.github.woxlo1.deploymc.core.deploy.DeploymentException;
import io.github.woxlo1.deploymc.core.deploy.DeploymentHash;
import io.github.woxlo1.deploymc.core.sandbox.SandboxAccessMode;
import io.github.woxlo1.deploymc.core.sandbox.SandboxPath;
import io.github.woxlo1.deploymc.core.sandbox.SandboxRejectionException;
import io.github.woxlo1.deploymc.core.sandbox.SandboxResolver;
import io.github.woxlo1.deploymc.core.staging.ApplicationObservation;
import io.github.woxlo1.deploymc.core.staging.ApplicationStrategy;
import io.github.woxlo1.deploymc.core.staging.CapabilityState;
import io.github.woxlo1.deploymc.core.staging.StagingArtifact;
import io.github.woxlo1.deploymc.core.staging.StagingManager;
import io.github.woxlo1.deploymc.core.staging.StagingManifest;
import io.github.woxlo1.deploymc.core.staging.StagingPaths;
import io.github.woxlo1.deploymc.core.staging.StagingRequest;
import io.github.woxlo1.deploymc.core.staging.StagingResult;
import io.github.woxlo1.deploymc.core.staging.TargetLoadState;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Server-free probe that exercises the real {@code core.staging} boundary against a target JAR
 * loaded by a separate, real server process.
 *
 * <p>The probe never writes the target. It records the active digest before and after staging,
 * refuses a loaded target that only advertises direct replacement, stages the replacement through
 * the declared update-folder capability, and writes a machine-readable result for the harness.
 */
public final class StagingProbe {

  static final String SCHEMA = "deploymc-staging-probe-v1";

  private StagingProbe() {}

  public static void main(String[] args) {
    int status = run(args, System.out, System.err);
    if (status != 0) {
      System.exit(status);
    }
  }

  static int run(String[] args, PrintStream out, PrintStream err) {
    ProbeOptions options;
    try {
      options = ProbeOptions.parse(args);
    } catch (IllegalArgumentException failure) {
      err.println("staging probe: " + failure.getMessage());
      return 2;
    }

    Map<String, Object> resultImpl = execute(options);
    try {
      Path parent = options.result().toAbsolutePath().getParent();
      if (parent != null) {
        Files.createDirectories(parent);
      }
      Files.write(options.result(), toJson(resultImpl).getBytes(StandardCharsets.UTF_8));
    } catch (IOException failure) {
      err.println("staging probe: could not write result: " + failure.getMessage());
      return 2;
    }

    boolean passed = Boolean.TRUE.equals(resultImpl.get("passed"));
    out.println("staging probe: " + (passed ? "pass" : "fail") + " (" + options.result() + ")");
    if (!passed) {
      String message = (String) resultImpl.get("probeErrorMessage");
      err.println(
          "staging probe: "
              + String.valueOf(resultImpl.get("probeErrorCode"))
              + " "
              + String.valueOf(resultImpl.get("probeErrorClass"))
              + (message == null ? "" : " " + message));
    }
    return passed ? 0 : 1;
  }

  static Map<String, Object> execute(ProbeOptions options) {
    Map<String, Object> resultImpl = new LinkedHashMap<String, Object>();
    resultImpl.put("schema", SCHEMA);
    resultImpl.put("deploymentId", options.deploymentId());
    resultImpl.put("target", options.target());
    resultImpl.put("dataFolders", options.dataFolders());
    resultImpl.put("sandboxRoot", options.sandboxRoot().toString());
    resultImpl.put("stagingRoot", options.stagingRoot().toString());
    resultImpl.put("declaredSha256", options.declaredSha256());

    boolean passed = true;
    try {
      resultImpl.put("uploadExists", Boolean.valueOf(Files.isRegularFile(options.upload())));
      byte[] upload = Files.readAllBytes(options.upload());
      String uploadSha256 = DeploymentHash.sha256Hex(upload);
      resultImpl.put("uploadSha256", uploadSha256);

      Files.createDirectories(options.stagingRoot());
      SandboxResolver stagingResolver = new SandboxResolver(options.stagingRoot());
      SandboxResolver targetResolver = new SandboxResolver(options.sandboxRoot());
      StagingManager manager = new StagingManager(stagingResolver);
      SandboxPath target = targetResolver.resolve(options.target(), SandboxAccessMode.WRITE);
      List<SandboxPath> dataFolders = new ArrayList<SandboxPath>();
      for (String folder : options.dataFolders()) {
        dataFolders.add(targetResolver.resolve(folder, SandboxAccessMode.READ));
      }

      Path targetPath = target.absolutePath();
      resultImpl.put("targetExists", Boolean.valueOf(Files.isRegularFile(targetPath)));
      String activeBefore = sha256(targetPath);
      resultImpl.put("activeBeforeSha256", activeBefore);

      if (options.inPlaceProbe()) {
        ProbeAccess access = probeInPlaceWrite(targetPath);
        resultImpl.put("inPlaceWriteOpen", access.state);
        if (access.error != null) {
          resultImpl.put("inPlaceWriteOpenError", access.error);
        }
      }

      boolean refused;
      String refusalCode;
      StagingRequest refusalRequest =
          StagingRequest.of(
              options.deploymentId(),
              0,
              target,
              targetResolver.rootIdentity(),
              dataFolders,
              upload,
              options.declaredSha256(),
              ApplicationObservation.of(
                  TargetLoadState.LOADED,
                  CapabilityState.UNAVAILABLE,
                  CapabilityState.UNAVAILABLE,
                  CapabilityState.AVAILABLE));
      try {
        manager.stage(refusalRequest, targetResolver, Instant.now());
        refused = false;
        refusalCode = null;
      } catch (DeploymentException failure) {
        refusalCode = failure.code();
        refused = DeploymentException.Reason.APPLICATION_UNSUPPORTED.code().equals(refusalCode);
        if (!refused) {
          throw failure;
        }
      }
      resultImpl.put("directReplaceRefused", Boolean.valueOf(refused));
      resultImpl.put("refusalCode", refusalCode);

      StagingRequest updateRequest =
          StagingRequest.of(
              options.deploymentId(),
              0,
              target,
              targetResolver.rootIdentity(),
              dataFolders,
              upload,
              options.declaredSha256(),
              ApplicationObservation.of(
                  TargetLoadState.LOADED,
                  CapabilityState.AVAILABLE,
                  CapabilityState.UNAVAILABLE,
                  CapabilityState.AVAILABLE));
      StagingResult staged = manager.stage(updateRequest, targetResolver, Instant.now());
      resultImpl.put("strategy", staged.strategy().wire());

      StagingArtifact artifact = staged.artifact();
      String artifactRelative =
          StagingPaths.artifact(
              options.deploymentId(), artifact.index(), StagingPaths.terminal(artifact.target()));
      Path artifactPath = options.stagingRoot().resolve(artifactRelative);
      String stagedSha256 = sha256(artifactPath);
      resultImpl.put("stagedRelative", artifactRelative);
      resultImpl.put("stagedSha256", stagedSha256);
      resultImpl.put("stagedByteCount", Long.valueOf(Files.size(artifactPath)));
      resultImpl.put("stagedDigestMatches", Boolean.valueOf(uploadSha256.equals(stagedSha256)));

      StagingManifest manifest = manager.readManifest(options.deploymentId());
      resultImpl.put("manifestArtifactCount", Integer.valueOf(manifest.artifacts().size()));
      resultImpl.put("manifestStagedSha256", manifest.artifact(0).stagedSha256());

      String activeAfter = sha256(targetPath);
      resultImpl.put("activeAfterSha256", activeAfter);
      resultImpl.put("activeUnchanged", Boolean.valueOf(activeBefore.equals(activeAfter)));

      List<String> partFiles = partFiles(options.stagingRoot());
      resultImpl.put("partFiles", partFiles);

      passed =
          refused
              && uploadSha256.equals(options.declaredSha256())
              && uploadSha256.equals(stagedSha256)
              && activeBefore.equals(activeAfter)
              && ApplicationStrategy.UPDATE_FOLDER.wire().equals(staged.strategy().wire())
              && partFiles.isEmpty();
    } catch (DeploymentException failure) {
      resultImpl.put("probeErrorCode", failure.code());
      resultImpl.put("probeErrorReason", failure.reason().name());
      resultImpl.put("probeErrorParameters", failure.parameters());
      if (failure.getCause() != null) {
        resultImpl.put("probeErrorCause", failure.getCause().toString());
      }
      passed = false;
    } catch (IOException failure) {
      resultImpl.put("probeErrorClass", failure.getClass().getName());
      resultImpl.put("probeErrorCode", "io");
      resultImpl.put("probeErrorMessage", failure.getMessage());
      if (failure instanceof NoSuchFileException) {
        resultImpl.put("probeErrorFile", ((NoSuchFileException) failure).getFile());
      }
      passed = false;
    } catch (SandboxRejectionException failure) {
      resultImpl.put("probeErrorClass", failure.getClass().getName());
      resultImpl.put("probeErrorCode", failure.messageKey());
      passed = false;
    } catch (RuntimeException failure) {
      resultImpl.put("probeErrorClass", failure.getClass().getName());
      resultImpl.put("probeErrorCode", "runtime");
      passed = false;
    }

    resultImpl.put("passed", Boolean.valueOf(passed));
    return resultImpl;
  }

  private static ProbeAccess probeInPlaceWrite(Path target) {
    FileChannel channel = null;
    try {
      // Open for write only. No truncation and no bytes are written, so the active JAR is intact
      // whether the operating system allows this open or rejects it.
      channel = FileChannel.open(target, StandardOpenOption.WRITE);
      return new ProbeAccess("allowed", null);
    } catch (IOException failure) {
      return new ProbeAccess("denied", failure.getClass().getSimpleName());
    } finally {
      if (channel != null) {
        try {
          channel.close();
        } catch (IOException ignored) {
          // The probe only records access; a close failure does not change the target.
        }
      }
    }
  }

  private static List<String> partFiles(Path root) throws IOException {
    List<String> parts = new ArrayList<String>();
    if (!Files.isDirectory(root)) {
      return parts;
    }
    try (Stream<Path> paths = Files.walk(root)) {
      paths
          .filter(Files::isRegularFile)
          .filter(path -> path.getFileName().toString().endsWith(".part"))
          .forEach(path -> parts.add(root.relativize(path).toString().replace('\\', '/')));
    }
    java.util.Collections.sort(parts);
    return parts;
  }

  private static String sha256(Path path) throws IOException {
    return DeploymentHash.sha256Hex(Files.readAllBytes(path));
  }

  private static final class ProbeAccess {
    private final String state;
    private final String error;

    private ProbeAccess(String state, String error) {
      this.state = state;
      this.error = error;
    }
  }

  private static String toJson(Object value) {
    StringBuilder json = new StringBuilder();
    writeJson(json, value);
    json.append('\n');
    return json.toString();
  }

  private static void writeJson(StringBuilder json, Object value) {
    if (value == null) {
      json.append("null");
    } else if (value instanceof String) {
      writeString(json, (String) value);
    } else if (value instanceof Boolean || value instanceof Number) {
      json.append(value.toString());
    } else if (value instanceof Map) {
      json.append('{');
      boolean first = true;
      for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
        if (!first) {
          json.append(',');
        }
        first = false;
        writeString(json, String.valueOf(entry.getKey()));
        json.append(':');
        writeJson(json, entry.getValue());
      }
      json.append('}');
    } else if (value instanceof Iterable) {
      json.append('[');
      boolean first = true;
      for (Object item : (Iterable<?>) value) {
        if (!first) {
          json.append(',');
        }
        first = false;
        writeJson(json, item);
      }
      json.append(']');
    } else {
      writeString(json, value.toString());
    }
  }

  private static void writeString(StringBuilder json, String value) {
    json.append('"');
    for (int index = 0; index < value.length(); index++) {
      char character = value.charAt(index);
      switch (character) {
        case '"':
          json.append("\\\"");
          break;
        case '\\':
          json.append("\\\\");
          break;
        case '\b':
          json.append("\\b");
          break;
        case '\f':
          json.append("\\f");
          break;
        case '\n':
          json.append("\\n");
          break;
        case '\r':
          json.append("\\r");
          break;
        case '\t':
          json.append("\\t");
          break;
        default:
          if (character < 0x20) {
            json.append(String.format("\\u%04x", Integer.valueOf(character)));
          } else {
            json.append(character);
          }
      }
    }
    json.append('"');
  }
}
