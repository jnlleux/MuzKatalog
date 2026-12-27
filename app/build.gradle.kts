import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Релиз кілтінің құпия сөздері keystore.properties файлында (ол Git-ке түспейді).
// Файл жоқ болса (мысалы, командаластың компьютерінде), релиз debug кілтімен жиналады.
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

// Кілттер api-keys.properties файлынан оқылады, local.properties ішіндегісі оны басып тастайды
val apiKeys = Properties().apply {
    listOf("api-keys.properties", "local.properties").map(rootProject::file).filter { it.exists() }.forEach { file ->
        file.inputStream().use { load(it) }
    }
}

android {
    namespace = "kz.student.muzkatalog"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "kz.student.muzkatalog"
        minSdk = 26 // PBKDF2WithHmacSHA256 мен java.util.Base64 Android 8.0-ден бастап бар
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        // BuildConfig атауы → файлдағы кілт
        mapOf(
            "JAMENDO_CLIENT_ID" to "jamendo.clientId",
            "YOUTUBE_API_KEY" to "youtube.apiKey",
            "SUPABASE_URL" to "supabase.url",
            "SUPABASE_KEY" to "supabase.key"
        ).forEach { (name, key) ->
            buildConfigField("String", name, "\"${apiKeys.getProperty(key, "").trim()}\"")
        }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: кодты қысқарту, атауларды жасыру, оңтайландыру (15-дәріс)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName(if (keystoreFile.exists()) "release" else "debug")
        }
    }
    sourceSets {
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true // BuildConfig.DEBUG арқылы логты релизде өшіреміз
    }
}

// Room дерекқор схемасын JSON түрінде сақтайды (Git-ке қосылады)
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.coil.compose)

    debugImplementation(libs.leakcanary)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Эмуляторда жүретін тесттер: Room DAO және WorkManager
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
