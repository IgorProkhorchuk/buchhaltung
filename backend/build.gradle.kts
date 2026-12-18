plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.allopen)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.quarkus)
}

val contentGenerator = configurations.create("contentGenerator")

dependencies {
    contentGenerator(project(":content-generator"))
    implementation(enforcedPlatform(libs.quarkus.bom))
    implementation(project(":shared-core"))
    implementation("io.quarkus:quarkus-rest-qute")
    implementation("io.quarkus:quarkus-kotlin")
    implementation("io.quarkus:quarkus-rest-kotlin-serialization")
    implementation("io.quarkus:quarkus-arc")
    implementation("io.quarkus:quarkus-rest")
    implementation("io.quarkus:quarkus-agroal")
    implementation("io.quarkus:quarkus-flyway")
    implementation("io.quarkus:quarkus-mailer")
    implementation("io.quarkus:quarkus-elytron-security-jdbc")
    implementation(libs.exposed.core)
    implementation(libs.exposed.jdbc)
    runtimeOnly(libs.sqlite.jdbc)
    implementation(kotlin("stdlib-jdk8"))

    testImplementation("io.quarkus:quarkus-junit")
    testImplementation(libs.rest.assured)
    testImplementation(libs.assertj.core)
    testImplementation(project(":content-generator"))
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
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

val generatedSite = layout.buildDirectory.dir("generated/learning-site")
val generatedTestSite = layout.buildDirectory.dir("generated/test-learning-site")
val testLearningContent = layout.buildDirectory.dir("generated/test-learning-content")
val preview = providers.gradleProperty("learning.preview").orElse("false")

val generateLearningSite = tasks.register<JavaExec>("generateLearningSite") {
    group = "build"
    description = "Validate Markdown content and generate learning HTML pages."
    classpath = contentGenerator
    mainClass.set("org.ichderbuchhalter.content.GenerateSiteKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
    inputs.dir(rootProject.layout.projectDirectory.dir("content"))
    inputs.property("includePreview", preview)
    outputs.dir(generatedSite)
    args(rootProject.file("content").absolutePath, generatedSite.get().asFile.absolutePath, preview.get())
}

val prepareTestLearningContent = tasks.register<Sync>("prepareTestLearningContent") {
    from(layout.projectDirectory.dir("src/test/fixtures/learning-site"))
    into(testLearningContent)
}

val generateTestLearningSite = tasks.register<JavaExec>("generateTestLearningSite") {
    dependsOn(prepareTestLearningContent)
    classpath = contentGenerator
    mainClass.set("org.ichderbuchhalter.content.GenerateSiteKt")
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(25)) })
    inputs.dir(testLearningContent)
    outputs.dir(generatedTestSite)
    args(testLearningContent.get().asFile.absolutePath, generatedTestSite.get().asFile.absolutePath, "false")
}

tasks.processResources {
    dependsOn(generateLearningSite)
    dependsOn(":web-trainer:jsBrowserProductionWebpack")
    from(project(":web-trainer").layout.buildDirectory.dir("kotlin-webpack/js/productionExecutable")) {
        include("trainer.js")
        into("META-INF/resources/js")
    }
    from(generatedSite) {
        exclude("preview/**")
        into("META-INF/resources")
    }
    doFirst {
        delete(destinationDir.resolve("META-INF/resources/courses"))
        delete(destinationDir.resolve("META-INF/resources/preview"))
        delete(destinationDir.resolve("META-INF/resources/exercise-revisions"))
    }
}

tasks.processTestResources {
    dependsOn(generateTestLearningSite)
    from(generatedTestSite) { into("META-INF/resources") }
    doFirst {
        delete(destinationDir.resolve("META-INF/resources/courses"))
        delete(destinationDir.resolve("META-INF/resources/exercise-revisions"))
    }
}
