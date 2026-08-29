import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.gms.google.services)
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

android {
    namespace = "com.example.techfixv1"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.example.techfixv1"
        minSdk = 33
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val imgKitPublic = localProperties.getProperty("IMAGEKIT_PUBLIC_KEY") ?: ""
        val imgKitPrivate = localProperties.getProperty("IMAGEKIT_PRIVATE_KEY") ?: ""
        val payHereMerchantId = localProperties.getProperty("PAYHERE_MERCHANT_ID") ?: ""
        val payHereMerchantSecret = localProperties.getProperty("PAYHERE_MERCHANT_SECRET") ?: ""

        buildConfigField("String", "IMAGEKIT_PUBLIC_KEY", "\"$imgKitPublic\"")
        buildConfigField("String", "IMAGEKIT_PRIVATE_KEY", "\"$imgKitPrivate\"")
        buildConfigField("String", "PAYHERE_MERCHANT_ID", "\"$payHereMerchantId\"")
        buildConfigField("String", "PAYHERE_MERCHANT_SECRET", "\"$payHereMerchantSecret\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    sourceSets {
        getByName("main") {
            res.srcDirs(
                "src/main/res",
                "src/main/res-layouts/activities",
                "src/main/res-layouts/customer",
                "src/main/res-layouts/admin",
                "src/main/res-layouts/technician"
            )
        }
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)

    // MapLibre for Maps
    implementation("org.maplibre.gl:android-sdk:11.4.0")
    
    // OkHttp for network requests
    implementation("com.squareup.okhttp3:okhttp:4.11.0")

    // PayHere Official Android SDK & Gson
    implementation("com.github.PayHereDevs:payhere-android-sdk:v3.0.18")
    implementation("com.google.code.gson:gson:2.10.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}