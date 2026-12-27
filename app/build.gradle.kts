import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Claude API 키는 GitHub에 올라가지 않는 local.properties에만 적는다.
val localProperties = Properties().apply { rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) } }

android {
    namespace = "com.dopanest.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dopanest.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
        // shortcut: 키가 APK에 들어가 꺼내 볼 수 있다. 시연용 폰에만 설치하고, 출시 전에 서버를 거치게 바꾼다.
        buildConfigField("String", "CLAUDE_KEY", "\"${localProperties.getProperty("claude.key", "").trim()}\"")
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
        resources.excludes += "META-INF/{AL2.0,LGPL2.1,DEPENDENCIES,LICENSE*,NOTICE*,INDEX.LIST}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.anthropic)
    debugImplementation(libs.compose.ui.tooling)
    testImplementation(libs.junit)
}
