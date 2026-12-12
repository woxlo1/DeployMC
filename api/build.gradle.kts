import io.github.woxlo1.deploymc.gradle.ApiSignatureCheckTask
import io.github.woxlo1.deploymc.gradle.ApiSignatureDumpTask
import org.gradle.api.tasks.javadoc.Javadoc
import org.gradle.external.javadoc.StandardJavadocDocletOptions

description = "Public Java API and immutable contract types for DeployMC."

dependencies {}

// Javadoc is a contract gate, not decoration: doclint checks every public member and `-Werror`
// turns a warning into a failure. The internal package is excluded from the published surface.
tasks.withType<Javadoc>().configureEach {
    // English diagnostics keep CI output deterministic on non-English hosts.
    options.locale = "en"
    val doclet = options as StandardJavadocDocletOptions
    doclet.encoding = "UTF-8"
    doclet.charSet = "UTF-8"
    doclet.addBooleanOption("Xdoclint:all", true)
    doclet.addBooleanOption("Werror", true)
    exclude("**/internal/**")
    isFailOnError = true
}

// The API artifact has never been released, so there is no previous JAR for japicmp to resolve.
// The gate compares the compiled public surface against a reviewed baseline signature file instead.
// It is offline, deterministic, and fails on any removed or changed public member.
val apiClassesDir = layout.buildDirectory.dir("classes/java/main")
val apiBaselineFile = layout.projectDirectory.file("baseline/api-signatures.txt")
val isWindowsHost = System.getProperty("os.name").lowercase().contains("windows")
val javapExecutablePath =
    File(System.getProperty("java.home"), "bin/javap" + if (isWindowsHost) ".exe" else "")
        .absolutePath

val dumpApiBaseline by
    tasks.registering(ApiSignatureDumpTask::class) {
        group = "verification"
        description =
            "Regenerates api/baseline/api-signatures.txt. Review the diff before committing it."
        classesDir.set(apiClassesDir)
        baseline.set(apiBaselineFile)
        javapExecutable.set(javapExecutablePath)
        dependsOn(tasks.named("classes"))
    }

val apiSignatureCheck by
    tasks.registering(ApiSignatureCheckTask::class) {
        group = "verification"
        description =
            "Fails when a public API member in the baseline was removed or changed (japicmp-equivalent)."
        classesDir.set(apiClassesDir)
        baseline.set(apiBaselineFile)
        javapExecutable.set(javapExecutablePath)
        dependsOn(tasks.named("classes"))
    }

tasks.named("check") {
    dependsOn(apiSignatureCheck)
    dependsOn(tasks.named("javadoc"))
}
