import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val voiceModelAssets = layout.buildDirectory.dir("generated/voiceModelAssets")
val prepareVoiceModel = tasks.register("prepareVoiceModel") {
    val modelZip = layout.buildDirectory.file("voiceModel/vosk-model-small-pl-0.22.zip")
    outputs.dir(voiceModelAssets)

    doLast {
        val archive = modelZip.get().asFile
        val downloaded = if (!archive.exists()) {
            archive.parentFile.mkdirs()
            val partial = archive.resolveSibling("${archive.name}.part")
            URI("https://alphacephei.com/vosk/models/vosk-model-small-pl-0.22.zip")
                .toURL().openStream().use { input ->
                    partial.outputStream().use { output -> input.copyTo(output) }
                }
            partial
        } else archive
        val digest = MessageDigest.getInstance("SHA-256")
        downloaded.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        val checksum = digest.digest().joinToString("") { "%02x".format(it) }
        check(checksum == "c4cd16498ea544f446f9e9a55cbd602b71cfe5a2b6f2b0834d81e1b6fce15f0d") {
            "Invalid Vosk model checksum: $downloaded"
        }
        if (downloaded != archive) {
            check(downloaded.renameTo(archive)) { "Could not save Vosk model: $archive" }
        }
        copy {
            from(zipTree(archive)) {
                eachFile { path = path.replaceFirst("vosk-model-small-pl-0.22/", "model-pl/") }
                includeEmptyDirs = false
            }
            into(voiceModelAssets)
        }
        voiceModelAssets.get().file("model-pl/uuid").asFile.writeText("vosk-model-small-pl-0.22")
    }
}

android {
    namespace = "com.example.cookingassistant"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.example.cookingassistant"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        compose = true
    }

    sourceSets["main"].assets.directories.add(voiceModelAssets.get().asFile.absolutePath)

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.named("preBuild") {
    dependsOn(prepareVoiceModel)
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-navigation3:2.11.0")
    implementation("androidx.navigation3:navigation3-runtime:1.1.7")
    implementation("androidx.navigation3:navigation3-ui:1.1.7")
    implementation("androidx.room3:room3-runtime:3.0.2")
    ksp("androidx.room3:room3-compiler:3.0.2")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    testImplementation("junit:junit:4.13.2")
}
