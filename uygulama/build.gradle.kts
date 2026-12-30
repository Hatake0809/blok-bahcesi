import java.util.Properties

plugins { id("com.android.application") }

val imza = Properties().apply {
    // İmza anahtarı yoksa yayın sürümü imzasız derlenir.
    (rootProject.extra["imza"] as String).takeIf { it.isNotEmpty() }?.let(::file)?.takeIf { it.isFile }?.reader()?.use(::load)
}

android {
    namespace = "blok.bahcesi"
    compileSdk = 37
    defaultConfig {
        applicationId = "blok.bahcesi"
        minSdk = 21
        targetSdk = 37
        versionCode = 5
        versionName = "1.4"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    signingConfigs {
        if (!imza.isEmpty) create("yayin") {
            storeFile = file(imza.getProperty("dosya"))
            storePassword = imza.getProperty("parola")
            keyAlias = imza.getProperty("ad")
            keyPassword = imza.getProperty("parola")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("yayin")
        }
        debug { applicationIdSuffix = ".deneme" }
    }
}

dependencies { testImplementation("junit:junit:4.13.2") }
