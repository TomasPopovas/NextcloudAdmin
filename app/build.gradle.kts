plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "ru.tomas.ncadmin"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.tomas.ncadmin"
        minSdk = 26
        targetSdk = 35
        // Версия берётся из тега (v1.2.3 → 1.2.3) в CI, локально — значение по умолчанию.
        val ver = System.getenv("ORBIT_VERSION")?.removePrefix("v") ?: "1.0.1"
        val parts = ver.split('.', '-').mapNotNull { it.toIntOrNull() } + listOf(0, 0, 0)
        versionName = ver
        versionCode = parts[0] * 10000 + parts[1] * 100 + parts[2]
    }

    androidResources {
        // Язык приложения можно выбрать в системных настройках Android 13+ (en, de, ru).
        generateLocaleConfig = true
    }

    signingConfigs {
        create("release") {
            // Незаданный секрет GitHub приходит пустой строкой, поэтому пустое значение = не задано.
            fun env(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }
            val ks = env("ORBIT_KEYSTORE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = env("ORBIT_KEYSTORE_PASSWORD")
                keyAlias = env("ORBIT_KEY_ALIAS") ?: "orbit"
                keyPassword = env("ORBIT_KEY_PASSWORD") ?: env("ORBIT_KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Без ключа в секретах репозитория релиз подписывается отладочным ключом.
            signingConfig = if (System.getenv("ORBIT_KEYSTORE") != null) signingConfigs.getByName("release")
            else signingConfigs.getByName("debug")
        }
        debug {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.browser)

    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
