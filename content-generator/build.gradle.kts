plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

dependencies {
    implementation(enforcedPlatform(libs.quarkus.bom))
    implementation("io.quarkus.qute:qute-core")
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)
    implementation(libs.snakeyaml.engine)
    implementation(libs.kotlinx.serialization.json)
}

kotlin { jvmToolchain(25) }
application { mainClass.set("org.ichderbuchhalter.content.GenerateSiteKt") }
