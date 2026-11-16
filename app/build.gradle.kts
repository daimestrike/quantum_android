plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

import java.util.Properties

/*
 * Боевой адрес сервера — свойство wbsurfApiUrl (gradle.properties или -P).
 * Ключ подписи — файл keystore.properties рядом с проектом, в git не попадает:
 *   storeFile=/путь/к/wbsurf-release.jks
 *   storePassword=…
 *   keyAlias=wbsurf
 *   keyPassword=…
 * Без них релиз не соберётся: приложение с адресом-заглушкой или подписанное
 * случайным ключом в магазин уходить не должно.
 */
val placeholderUrl = "https://example.invalid"
val releaseApiUrl = providers.gradleProperty("wbsurfApiUrl").getOrElse(placeholderUrl).trimEnd('/')
// Отладочная сборка ходит на локальный сервер; -PwbsurfDebugApiUrl=https://…
// направляет её на прод — проверить приложение на живых данных
val debugApiUrl = providers.gradleProperty("wbsurfDebugApiUrl").getOrElse("http://10.0.2.2:3000").trimEnd('/')
val releaseVersionCode = providers.gradleProperty("wbsurfVersionCode").getOrElse("1").toInt()
val releaseVersionName = providers.gradleProperty("wbsurfVersionName").getOrElse("0.1.0")
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKey = keystoreProps.getProperty("storeFile") != null

// Push через Firebase: значения из google-services.json (проект quantum-club).
// Пустой wbsurfFirebaseAppId — push выключен, уведомления приходят фоновой проверкой
fun prop(name: String, default: String = "") = providers.gradleProperty(name).getOrElse(default)
fun str(value: String) = "\"" + value.replace("\"", "") + "\""

android {
    namespace = "ru.wbsurf.club"
    compileSdk = 36

    defaultConfig {
        applicationId = "ru.wbsurf.club"
        minSdk = 26
        targetSdk = 36
        versionCode = releaseVersionCode
        versionName = releaseVersionName
        buildConfigField("String", "FIREBASE_APP_ID", str(prop("wbsurfFirebaseAppId")))
        buildConfigField("String", "FIREBASE_API_KEY", str(prop("wbsurfFirebaseApiKey")))
        buildConfigField("String", "FIREBASE_PROJECT_ID", str(prop("wbsurfFirebaseProjectId")))
        buildConfigField("String", "FIREBASE_SENDER_ID", str(prop("wbsurfFirebaseSenderId")))
        // Push через RuStore: id проекта из консоли RuStore (пустой — выключен)
        buildConfigField("String", "RUSTORE_PUSH_PROJECT_ID", str(prop("wbsurfRuStorePushProjectId")))
        // AppMetrica — только релиз: отладка и проверки не портят статистику
        buildConfigField("String", "APPMETRICA_KEY", str(""))
    }

    signingConfigs {
        if (hasReleaseKey) create("release") {
            storeFile = file(keystoreProps.getProperty("storeFile"))
            storePassword = keystoreProps.getProperty("storePassword")
            keyAlias = keystoreProps.getProperty("keyAlias")
            keyPassword = keystoreProps.getProperty("keyPassword")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            buildConfigField("String", "API_URL", "\"$debugApiUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            buildConfigField("String", "API_URL", "\"$releaseApiUrl\"")
            buildConfigField("String", "APPMETRICA_KEY", str(prop("wbsurfAppMetricaKey")))
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("release")
        }
        // Сборка как релиз (R8, сжатие ресурсов), но с отладочным ключом и
        // локальным сервером: проверить, что сжатие ничего не сломало,
        // до отправки в магазин
        create("qa") {
            initWith(getByName("release"))
            applicationIdSuffix = ".qa"
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("String", "API_URL", "\"http://10.0.2.2:3000\"")
            buildConfigField("String", "APPMETRICA_KEY", str(""))
            matchingFallbacks += "release"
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
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.browser)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    // Жидкое стекло: преломление и размытие того, что под кнопкой (API 31+/33+, ниже — полупрозрачная заливка)
    implementation(libs.kyant.backdrop)
    implementation(libs.coil.network.okhttp)
    // QR визитки: рисуем сами, сканер — без сервисов Google (телефоны из RuStore)
    implementation(libs.zxing.core)
    implementation(libs.zxing.embedded) { isTransitive = false }

    // Уведомления: фоновая проверка сервера и push через Firebase
    implementation(libs.androidx.work)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.rustore.push)
    // Аналитика (только релиз, см. APPMETRICA_KEY)
    implementation(libs.appmetrica)
}

// Релиз для магазина: только с боевым https-адресом и своим ключом подписи
tasks.matching { it.name in setOf("assembleRelease", "bundleRelease") }.configureEach {
    doFirst {
        check(releaseApiUrl != placeholderUrl && releaseApiUrl.startsWith("https://")) {
            "Укажите боевой адрес сервера: -PwbsurfApiUrl=https://… (сейчас $releaseApiUrl)"
        }
        check(hasReleaseKey) { "Нет keystore.properties с ключом подписи — см. комментарий в начале app/build.gradle.kts" }
    }
}
