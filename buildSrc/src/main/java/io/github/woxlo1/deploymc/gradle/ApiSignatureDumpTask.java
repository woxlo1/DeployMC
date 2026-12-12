package io.github.woxlo1.deploymc.gradle;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputDirectory;
import org.gradle.api.tasks.OutputFile;
import org.gradle.api.tasks.TaskAction;

/**
 * Regenerates the reviewed public-surface baseline of the Java API.
 *
 * <p>Run only for an intentional API change, then review the baseline diff before committing it.
 */
public abstract class ApiSignatureDumpTask extends DefaultTask {

  @InputDirectory
  public abstract DirectoryProperty getClassesDir();

  @OutputFile
  public abstract RegularFileProperty getBaseline();

  @Input
  public abstract Property<String> getJavapExecutable();

  @TaskAction
  public void dump() {
    File classesDir = getClassesDir().get().getAsFile();
    File baseline = getBaseline().get().getAsFile();
    File javap = new File(getJavapExecutable().get());
    try {
      List<String> entries = ApiSignature.collect(classesDir, javap);
      ApiSignature.write(baseline, entries);
      getLogger().lifecycle("Wrote {} API surface entries to {}", entries.size(), baseline);
    } catch (IOException exception) {
      throw new GradleException("could not write the Java API surface baseline", exception);
    }
  }
}
