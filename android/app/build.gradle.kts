import org.jetbrains.kotlin.gradle.dsl.JvmTarget

fun androidVersionCode(name: String): Int {
    val parts = name.split(".")
    require(parts.size in 2..3 && parts.all { it.toIntOrNull() != null }) { "version must be year.month or year.month.patch, got '$name'" }
    val numbers = parts.map { it.toInt() }
    val patch = numbers.getOrElse(2) { 0 }
    require(numbers[1] < 100 && patch < 100) { "month and patch must be under 100, got '$name'" }
    return numbers[0] * 10000 + numbers[1] * 100 + patch
}

val moodVersion = (findProperty("version") as String?)?.takeIf { it != "unspecified" } ?: "0.01"
val signing = System.getenv("ANDROID_STORE_FILE")?.takeIf { it.isNotBlank() }

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.syncloud.mood"
    compileSdk = 36
    System.getenv("ANDROID_BUILD_TOOLS")?.let { buildToolsVersion = it }

    defaultConfig {
        applicationId = "org.syncloud.mood"
        minSdk = 26
        targetSdk = 36
        versionCode = androidVersionCode(moodVersion)
        versionName = moodVersion
        testInstrumentationRunner = "org.syncloud.mood.store.StoreRunner"
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    androidResources {
        noCompress += "onnx"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
        }
    }

    signingConfigs {
        create("release") {
            if (signing != null) {
                storeFile = file(signing)
                storePassword = System.getenv("ANDROID_STORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            ndk {
                abiFilters += "x86_64"
            }
        }
        release {
            isMinifyEnabled = false
            if (signing != null) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("androidTest") {
            assets.srcDir(project(":previews").layout.buildDirectory.dir("assets"))
        }
    }
}

tasks.matching { it.name == "mergeDebugAndroidTestAssets" }.configureEach {
    dependsOn(":previews:render")
}

configurations.configureEach {
    if (name.endsWith("UnitTestRuntimeClasspath")) {
        exclude(group = "com.microsoft.onnxruntime", module = "onnxruntime-android")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(files("libs/spotify-app-remote-release-0.8.0.aar"))
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.spotify.android:auth:5.0.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.sqlite:sqlite:2.5.2")
    implementation("androidx.sqlite:sqlite-framework:2.5.2")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.32.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("androidx.sqlite:sqlite-bundled-jvm:2.5.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.32.0")
    androidTestImplementation(project(":catalogue"))
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
    androidTestImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
