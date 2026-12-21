import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.friday.assistant"
    ndkVersion = "28.2.13676358"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.friday.assistant"
        minSdk = 35
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
        ndk { abiFilters += "arm64-v8a" }
        externalNativeBuild.cmake {
            arguments += listOf("-DANDROID_STL=c++_static", "-DCMAKE_BUILD_TYPE=Release")
            targets += "friday"
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    externalNativeBuild.cmake {
        path = file("src/main/cpp/CMakeLists.txt")
        version = "3.22.1"
    }
    sourceSets["main"].assets.directories.add("../.speech/assets")
    androidResources { noCompress += "bin" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    buildTypes {
        debug { isDebuggable = true }
        release {
            isDebuggable = false
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val speechAssets = rootProject.file(".speech/assets/ggml-tiny-q5_1.bin")
val speechHeader = rootProject.file(".speech/whisper.cpp-1.9.6/include/whisper.h")
val verifySpeech = tasks.register("verifySpeech") {
    doLast {
        check(speechHeader.isFile && speechAssets.isFile) { "Run tools/prepare-speech.ps1 before building" }
        val digest = MessageDigest.getInstance("SHA-256")
        speechAssets.inputStream().buffered().use { input ->
            val chunk = ByteArray(65536)
            while (true) {
                val count = input.read(chunk)
                if (count < 0) break
                digest.update(chunk, 0, count)
            }
        }
        check(digest.digest().joinToString("") { "%02x".format(it) } ==
            "818710568da3ca15689e31a743197b520007872ff9576237bda97bd1b469c3d7") {
            "Whisper model checksum failed. Run tools/prepare-speech.ps1."
        }
    }
}
tasks.named("preBuild") { dependsOn(verifySpeech) }

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.activity)
    implementation(libs.material3)
    implementation(libs.lifecycle.compose)
    implementation(libs.viewmodel)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.test.ext)
    androidTestImplementation(libs.runner)
    androidTestImplementation(libs.compose.test)
}
