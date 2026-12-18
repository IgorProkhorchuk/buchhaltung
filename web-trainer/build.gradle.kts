import org.jetbrains.kotlin.gradle.DelicateKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalJsTestDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

tasks.matching { it.name == "kotlinInstallPlaywrightBrowsers" }.configureEach {
    onlyIf("Use the explicitly selected local browser") {
        !providers.environmentVariable("CHROMIUM_BIN").isPresent
    }
}

// Kotlin 2.4.20's test shell uses a CDN; serve the installed Mocha with the test bundle.
tasks.matching { it.name == "prepareWebpackBundleForKotlinJsTests" }.configureEach {
    inputs.files(provider {
        tasks.named("jsTestTestDevelopmentExecutableCompileSync").get().outputs.files
    })
    val mocha = rootProject.layout.buildDirectory.dir("js/node_modules/mocha")
    val authenticationScript = project(":backend").layout.projectDirectory.file("src/main/resources/META-INF/resources/js/auth.js")
    inputs.file(authenticationScript)
    inputs.files(mocha.map { listOf(it.file("mocha.js"), it.file("mocha.css")) })
    doLast {
        val output = layout.buildDirectory.dir("kotlinJsTest/dist").get().asFile
        copy {
            from(mocha) { include("mocha.js", "mocha.css") }
            from(authenticationScript)
            into(output)
        }
        val html = output.resolve("test.html")
        html.writeText(html.readText().replace("https://unpkg.com/mocha/", ""))
    }
}

kotlin {
    js {
        browser {
            @OptIn(ExperimentalJsTestDsl::class, DelicateKotlinGradlePluginApi::class)
            test {
                headless = true
                chromium {
                    providers.environmentVariable("CHROMIUM_BIN").orNull?.let {
                        customBrowserExecutable.set(file(it))
                    }
                    launchArgs.add("--no-sandbox")
                }
            }
            commonWebpackConfig {
                outputFileName = "trainer.js"
            }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared-core"))
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
