plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.tarifdefteri.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.tarifdefteri.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.cardview)

    // Room Veritabanı (CRUD işlemleri)
    implementation(libs.room.runtime)
    annotationProcessor(libs.room.compiler)

    // Retrofit & Gson (TheMealDB REST API)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    // Glide (Tarif görselleri)
    implementation(libs.glide)

    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}
