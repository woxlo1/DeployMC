plugins {
    `java-library`
}

description = "Sample third-party plugin that extends DeployMC through the public Java API."

dependencies {
    api(project(":api"))
}
