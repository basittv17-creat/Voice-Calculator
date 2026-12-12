import java.security.MessageDigest

plugins {
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("androidx.room")
}

// Section 24 bundles both immutable packs in the normal app when delivered.
val bundledRoot = file("offline-speech")
val bundledSpeech = bundledRoot.exists()
val evaluateSpeech = !bundledSpeech && providers.gradleProperty("evaluateSpeech").orNull == "true"
val includeSpeech = bundledSpeech || evaluateSpeech
val speechRoot = if (bundledSpeech) bundledRoot else file("local-speech")
val speechLanguages = if (bundledSpeech) setOf("ur", "hi")
    else providers.gradleProperty("speechLanguages").orElse("ur,hi").get().split(",").map { it.trim() }.toSet()
require(speechLanguages.isNotEmpty() && speechLanguages.all { it in setOf("ur", "hi") })
val runtime = speechRoot.resolve("sherpa-onnx-2.0.1.aar")

fun verifySpeechFile(input: File, expected: String) {
    val digest = MessageDigest.getInstance("SHA-256")
    input.inputStream().buffered().use { stream ->
        val buffer = ByteArray(65536)
        while (true) {
            val count = stream.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    check(digest.digest().joinToString("") { "%02x".format(it) } == expected) {
        "Speech file integrity check failed for ${input.name}"
    }
}

if (includeSpeech) {
    verifySpeechFile(runtime, "a8d09d1d32f3eb8520482c6d3d43fae674681c5b050385967c70a3c2c9bf0ee7")
    val assets = speechRoot.resolve("assets")
    val listed = file("speech-files.sha256").readLines().filter { it.substringAfter("models/").substringBefore("/") in speechLanguages }.map { line ->
        val (hash, size, relative) = line.split("  ")
        val input = assets.resolve(relative)
        check(input.isFile && input.length() == size.toLong()) { "Missing or incomplete $relative" }
        verifySpeechFile(input, hash)
        input
    }
    val weightFiles = assets.resolve("models").walkTopDown().filter { it.isFile }.toSet()
    check(listed.size == speechLanguages.size * 5 && weightFiles == listed.toSet())
    if (bundledSpeech) {
        for (notice in listOf("Shruti-LICENSE", "Shruti-NOTICE", "sherpa-onnx-LICENSE",
            "onnxruntime-LICENSE", "onnxruntime-ThirdPartyNotices.txt")) {
            check(assets.resolve("speech-notices/$notice").isFile) { "Missing upstream notice: $notice" }
        }
    }
}

android {
    namespace = "com.awasigogera.voicecalculator"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.awasigogera.voicecalculator"
        minSdk = 24
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "1.0"
        buildConfigField("boolean", "BUNDLED_SPEECH", bundledSpeech.toString())
    }

    sourceSets.named("main") {
        kotlin.directories += if (includeSpeech) "src/evaluation/kotlin" else "src/standard/kotlin"
        if (includeSpeech) assets.directories += speechRoot.resolve("assets").absolutePath
    }
    if (includeSpeech) {
        androidResources { noCompress += "onnx" }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
    if (includeSpeech) implementation(files(runtime))
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.activity:activity-ktx:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
}
