package io.github.woxlo1.deploymc.tests.staging;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable command-line input for one staging probe run. */
final class ProbeOptions {

  private final Path sandboxRoot;
  private final Path stagingRoot;
  private final String target;
  private final List<String> dataFolders;
  private final Path upload;
  private final String declaredSha256;
  private final String deploymentId;
  private final Path result;
  private final boolean inPlaceProbe;

  private ProbeOptions(
      Path sandboxRoot,
      Path stagingRoot,
      String target,
      List<String> dataFolders,
      Path upload,
      String declaredSha256,
      String deploymentId,
      Path result,
      boolean inPlaceProbe) {
    this.sandboxRoot = sandboxRoot;
    this.stagingRoot = stagingRoot;
    this.target = target;
    this.dataFolders = Collections.unmodifiableList(new ArrayList<String>(dataFolders));
    this.upload = upload;
    this.declaredSha256 = declaredSha256;
    this.deploymentId = deploymentId;
    this.result = result;
    this.inPlaceProbe = inPlaceProbe;
  }

  static ProbeOptions parse(String[] args) {
    Path sandboxRoot = null;
    Path stagingRoot = null;
    String target = null;
    List<String> dataFolders = new ArrayList<String>();
    Path upload = null;
    String declaredSha256 = null;
    String deploymentId = null;
    Path result = null;
    boolean inPlaceProbe = true;

    for (int index = 0; index < args.length; index++) {
      String argument = args[index];
      if ("--skip-in-place-probe".equals(argument)) {
        inPlaceProbe = false;
      } else if ("--sandbox-root".equals(argument)) {
        sandboxRoot = Paths.get(value(args, index, argument));
        index++;
      } else if ("--staging-root".equals(argument)) {
        stagingRoot = Paths.get(value(args, index, argument));
        index++;
      } else if ("--target".equals(argument)) {
        target = value(args, index, argument);
        index++;
      } else if ("--data-folder".equals(argument)) {
        dataFolders.add(value(args, index, argument));
        index++;
      } else if ("--upload".equals(argument)) {
        upload = Paths.get(value(args, index, argument));
        index++;
      } else if ("--declared-sha256".equals(argument)) {
        declaredSha256 = value(args, index, argument);
        index++;
      } else if ("--deployment-id".equals(argument)) {
        deploymentId = value(args, index, argument);
        index++;
      } else if ("--result".equals(argument)) {
        result = Paths.get(value(args, index, argument));
        index++;
      } else {
        throw new IllegalArgumentException("unknown argument: " + argument);
      }
    }

    require(sandboxRoot, "--sandbox-root");
    require(stagingRoot, "--staging-root");
    require(target, "--target");
    require(upload, "--upload");
    require(declaredSha256, "--declared-sha256");
    require(deploymentId, "--deployment-id");
    require(result, "--result");
    return new ProbeOptions(
        sandboxRoot,
        stagingRoot,
        target,
        dataFolders,
        upload,
        declaredSha256,
        deploymentId,
        result,
        inPlaceProbe);
  }

  private static String value(String[] args, int index, String name) {
    if (index + 1 >= args.length) {
      throw new IllegalArgumentException(name + " requires a value");
    }
    String value = args[index + 1];
    if (value.isEmpty()) {
      throw new IllegalArgumentException(name + " must not be empty");
    }
    return value;
  }

  private static void require(Object value, String name) {
    if (value == null) {
      throw new IllegalArgumentException("missing " + name);
    }
  }

  Path sandboxRoot() {
    return sandboxRoot;
  }

  Path stagingRoot() {
    return stagingRoot;
  }

  String target() {
    return target;
  }

  List<String> dataFolders() {
    return dataFolders;
  }

  Path upload() {
    return upload;
  }

  String declaredSha256() {
    return declaredSha256;
  }

  String deploymentId() {
    return deploymentId;
  }

  Path result() {
    return result;
  }

  boolean inPlaceProbe() {
    return inPlaceProbe;
  }
}
