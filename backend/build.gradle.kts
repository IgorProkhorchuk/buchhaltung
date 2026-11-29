plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.allopen)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.quarkus)
}

dependencies {
    implementation(enforcedPlatform(libs.quarkus.bom))
    implementation(project(":shared-core"))
    implementation("io.quarkus:quarkus-rest-qute")
    implementation("io.quarkus:quarkus-kotlin")
    implementation("io.quarkus:quarkus-rest-kotlin-serialization")
    implementation("io.quarkus:quarkus-arc")
    implementation("io.quarkus:quarkus-rest")
    implementation(kotlin("stdlib-jdk8"))
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)

    testImplementation("io.quarkus:quarkus-junit")
    testImplementation(libs.rest.assured)
    testImplementation(libs.assertj.core)
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25)
        javaParameters.set(true)
    }
}

allOpen {
    annotation("jakarta.ws.rs.Path")
    annotation("jakarta.enterprise.context.ApplicationScoped")
    annotation("jakarta.persistence.Entity")
    annotation("io.quarkus.test.junit.QuarkusTest")
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.processResources {
    dependsOn(":web-trainer:jsBrowserProductionWebpack")
    from(project(":web-trainer").layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable")) {
        include("trainer.js")
        into("META-INF/resources/js")
    }
}
