package io.github.woxlo1.deploymc.core.jar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.TreeSet;

/** Normalized metadata extracted from one accepted descriptor entry. */
public final class JarDescriptor {

  private final JarDescriptorFamily family;
  private final String entryName;
  private final String name;
  private final String version;
  private final String main;
  private final String apiVersion;
  private final String load;
  private final List<String> dependencies;
  private final List<String> softDependencies;
  private final List<String> loadBefore;

  public JarDescriptor(
      JarDescriptorFamily family,
      String entryName,
      String name,
      String version,
      String main,
      String apiVersion,
      String load,
      List<String> dependencies,
      List<String> softDependencies,
      List<String> loadBefore) {
    this.family = Objects.requireNonNull(family, "family");
    this.entryName = Objects.requireNonNull(entryName, "entryName");
    this.name = Objects.requireNonNull(name, "name");
    this.version = Objects.requireNonNull(version, "version");
    this.main = Objects.requireNonNull(main, "main");
    this.apiVersion = apiVersion;
    this.load = load;
    this.dependencies = sorted(dependencies);
    this.softDependencies = sorted(softDependencies);
    this.loadBefore = sorted(loadBefore);
  }

  public JarDescriptorFamily family() {
    return family;
  }

  public String entryName() {
    return entryName;
  }

  public String name() {
    return name;
  }

  public String version() {
    return version;
  }

  public String main() {
    return main;
  }

  public String apiVersion() {
    return apiVersion;
  }

  public String load() {
    return load;
  }

  public List<String> dependencies() {
    return dependencies;
  }

  public List<String> softDependencies() {
    return softDependencies;
  }

  public List<String> loadBefore() {
    return loadBefore;
  }

  private static List<String> sorted(List<String> source) {
    if (source == null || source.isEmpty()) {
      return Collections.emptyList();
    }
    TreeSet<String> unique = new TreeSet<String>(String.CASE_INSENSITIVE_ORDER);
    unique.addAll(source);
    return Collections.unmodifiableList(new ArrayList<String>(unique));
  }
}
