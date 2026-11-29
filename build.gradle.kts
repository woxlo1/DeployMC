import com.diffplug.gradle.spotless.SpotlessExtension
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.bundling.Jar
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.testing.Test
import org.gradle.jvm.toolchain.JavaLanguageVersion

plugins {
    base
    alias(libs.plugins.spotless) apply false
    alias(libs.plugins.shadow) apply false
}

allprojects {
    group = "io.github.woxlo1.deploymc"
    version = providers.gradleProperty("deploymcVersion").getOrElse("0.1.0-SNAPSHOT")

    repositories {
        mavenCentral()
    }
}

val libsCatalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "com.diffplug.spotless")

    extensions.configure<JavaPluginExtension> {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(8)
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-options"))
    }

    tasks.withType<Jar>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("passed", "skipped", "failed")
        }
    }

    dependencies {
        "testImplementation"(libsCatalog.findLibrary("junit-jupiter").get())
        "testRuntimeOnly"(libsCatalog.findLibrary("junit-platform-launcher").get())
    }

    extensions.configure<SpotlessExtension> {
        java {
            googleJavaFormat(libsCatalog.findVersion("google-java-format").get().requiredVersion)
            removeUnusedImports()
            trimTrailingWhitespace()
            endWithNewline()
        }
        format("misc") {
            target("*.md", ".gitignore", ".gitattributes", ".editorconfig")
            trimTrailingWhitespace()
            endWithNewline()
        }
    }
}

val webDir = rootProject.layout.projectDirectory.dir("web")
val pnpmExecutable =
    if (System.getProperty("os.name").lowercase().contains("windows")) "pnpm.cmd" else "pnpm"

val installWebDependencies =
    tasks.register<Exec>("installWebDependencies") {
      group = "web"
      description = "Installs the pinned Web UI dependencies with pnpm."
      workingDir(webDir.asFile)
      executable = pnpmExecutable
      args("install", "--frozen-lockfile")
      inputs.files(webDir.file("package.json"), webDir.file("pnpm-lock.yaml"))
      outputs.dir(webDir.dir("node_modules/.pnpm"))
    }

val buildWeb =
    tasks.register<Exec>("buildWeb") {
      group = "web"
      description = "Builds web/ and prepares web/dist for embedding in the plugin JAR."
      dependsOn(installWebDependencies)
      workingDir(webDir.asFile)
      executable = pnpmExecutable
      args("build")
      inputs.files(
        webDir.file("package.json"),
        webDir.file("pnpm-lock.yaml"),
        webDir.file("index.html"),
        webDir.file("tsconfig.json"),
        webDir.file("vite.config.ts"),
        webDir.file("budget.json"),
      )
      inputs.dir(webDir.dir("src"))
      inputs.dir(webDir.dir("scripts"))
      outputs.dir(webDir.dir("dist"))
      outputs.dir(webDir.dir("reports"))
    }

tasks.register("verifyJava8") {
    group = "verification"
    description = "Checks that production class files target Java 8 bytecode."
    val classDirectories = subprojects.map { it.layout.buildDirectory.dir("classes/java/main") }
    dependsOn(subprojects.map { it.tasks.named("classes") })
    inputs.files(classDirectories).withPropertyName("classDirectories")
    doLast {
        inputs.files.files.forEach { classesDir ->
            if (!classesDir.exists()) {
                return@forEach
            }
            classesDir.walkTopDown().filter { it.isFile && it.extension == "class" }.forEach { file ->
                file.inputStream().use { stream ->
                    stream.skip(6)
                    val major = (stream.read() shl 8) or stream.read()
                    check(major <= 52) {
                        "Class ${file.relativeTo(classesDir)} targets bytecode $major; expected 52 (Java 8) or lower"
                    }
                }
            }
        }
    }
}
