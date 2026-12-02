pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

rootProject.name = "ich-der-buchhalter"

include(":backend", ":shared-core", ":web-trainer", ":content-generator")
