plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Met deze omgevingsvariabelen (bijv. GitHub Secrets) wordt met de echte sleutel ondertekend.
// Zonder deze variabelen gebruikt de build de openbare testsleutel uit signing/.
val releaseKeystore: String? = System.getenv("FIDYO_KEYSTORE_FILE")

android {
    namespace = "nl.fidyo.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "nl.fidyo.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "0.7.3"
        // Voor een kopie van FIDYO in een ander project: -PupdateUrl=…
        val updateUrl = providers.gradleProperty("updateUrl")
            .getOrElse("https://github.com/yojaspam-creator/app-voor-video-downloaden/releases/latest/download/update.json")
        buildConfigField("String", "UPDATE_URL", "\"$updateUrl\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("fidyo") {
            if (releaseKeystore != null) {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("FIDYO_KEYSTORE_PASSWORD")
                keyAlias = "fidyo"
                keyPassword = storePassword
            } else {
                storeFile = rootProject.file("signing/fidyo-test.jks")
                storePassword = "fidyo-test"
                keyAlias = "fidyo-test"
                keyPassword = "fidyo-test"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("fidyo")
        }
        release {
            signingConfig = signingConfigs.getByName("fidyo")
            // De downloadlibrary gebruikt reflectie; verkleinen levert nauwelijks winst op
            // omdat vrijwel de hele APK uit ffmpeg en Python bestaat.
            isMinifyEnabled = false
        }
    }

    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = true
        }
    }

    packaging {
        jniLibs {
            // Verplicht: Android mag de meegeleverde programma's alleen uitvoeren als ze zijn uitgepakt.
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
            excludes += "lib/x86/**"
        }
        resources.excludes += setOf("META-INF/{AL2.0,LGPL2.1}", "META-INF/DEPENDENCIES")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions.unitTests {
        isIncludeAndroidResources = true
        all { it.maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1) }
    }
}

kotlin {
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.work)
    implementation(libs.androidx.datastore)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.coil.compose)
    implementation(libs.coil.network)

    implementation(libs.kotlinx.coroutines)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.media3.exoplayer)
    implementation(libs.youtubedl.library)
    implementation(libs.youtubedl.ffmpeg)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    debugImplementation(platform(libs.compose.bom))
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
