package io.github.woxlo1.deploymc.gradle;

import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.TaskAction;

/**
 * Fails when a public API member recorded in the baseline was removed or changed.
 *
 * <p>This is the offline equivalent of a japicmp gate for an artifact that has never been released,
 * so no previous JAR exists to compare against. Additions are reported but allowed, because a
 * minor release may add API.
 */
public abstract class ApiSignatureCheckTask extends DefaultTask {

  @InputDirectory
  public abstract DirectoryProperty getClassesDir();

  @InputFile
  public abstract RegularFileProperty getBaseline();

  @Input
  public abstract Property<String> getJavapExecutable();

  @TaskAction
  public void check() {
    File classesDir = getClassesDir().get().getAsFile();
    File baselineFile = getBaseline().get().getAsFile();
    File javap = new File(getJavapExecutable().get());
    try {
      Set<String> current = new HashSet<String>(ApiSignature.collect(classesDir, javap));
      Set<String> baseline = ApiSignature.read(baselineFile);
      List<String> added = ApiSignature.difference(current, baseline);
      List<String> removed = ApiSignature.difference(baseline, current);
      if (!added.isEmpty()) {
        getLogger()
            .lifecycle(
                "API surface additions (allowed in a minor release; record them in the changelog):\n"
                    + String.join("\n", added));
      }
      if (!removed.isEmpty()) {
        throw new GradleException(
            "API incompatibility: the following public members were removed or changed:\n"
                + String.join("\n", removed)
                + "\nIf the change is intentional, bump the major version, record it in "
                + "specification/api/CHANGELOG.md, and refresh the baseline with "
                + ":api:dumpApiBaseline.");
      }
    } catch (IOException exception) {
      throw new GradleException("could not compare the Java API surface", exception);
    }
  }
}
