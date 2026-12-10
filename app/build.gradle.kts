import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Imzalama bilgileri depoda TUTULMAZ: `keystore.properties` yoksa (yeni
// klonlayan biri) derleme debug anahtariyla yapilir, boylece proje yine
// acilip calisir. Yayin APK'si bu dosya varsa kendi anahtariyla imzalanir.
val imzaDosyasi = rootProject.file("keystore.properties")
val imza = Properties().apply {
    if (imzaDosyasi.exists()) imzaDosyasi.inputStream().use { load(it) }
}

android {
    namespace = "app.transread.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.transread.android"
        minSdk = 26
        targetSdk = 37
        versionCode = 5
        versionName = "1.1.3"
    }

    // Yalnizca iki dil paketlenir: APK'da kullanilmayan yereller yer kaplamasin.
    androidResources {
        localeFilters += listOf("tr", "en")
    }

    if (imza.getProperty("storeFile") != null) {
        signingConfigs {
            create("yayin") {
                storeFile = file(imza.getProperty("storeFile"))
                storePassword = imza.getProperty("storePassword")
                keyAlias = imza.getProperty("keyAlias")
                keyPassword = imza.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // PDFBox yansima kullaniyor; kucultme acikken koruma kurallari
            // devrede (proguard-rules.pro). Kucultme APK'yi ~%35 kucultuyor.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (imza.getProperty("storeFile") != null) {
                signingConfigs.getByName("yayin")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/LICENSE*",
            "META-INF/NOTICE*",
            "META-INF/DEPENDENCIES",
        )
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")

    val compose = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(compose)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-text")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")

    // Tasarim onizlemeleri: Android Studio'da "Design/Split" sekmesi bunlari
    // cizer. Compose'da layout XML'i yok; tasarim @Preview ile gorulur.
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // PDF metnini KONUMLU cikarir (PdfRenderer yalnizca goruntu verir).
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    testImplementation("junit:junit:4.13.2")
    // JVM testlerinde android.jar'in bos `org.json` siniflari yerine gercek
    // uygulama kullanilsin diye.
    testImplementation("org.json:json:20240303")
}
