plugins {
    application
}

description = "Server-free probe used by the WP-5.3 loaded-JAR staging harness."

dependencies {
    implementation(project(":core"))
}

application {
    mainClass.set("io.github.woxlo1.deploymc.tests.staging.StagingProbe")
    applicationName = "deploymc-staging-probe"
}
