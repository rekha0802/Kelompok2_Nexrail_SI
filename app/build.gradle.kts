plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.nexrail"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.nexrail"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Menjaga versi pustaka Firebase tetap sesuai.
    implementation(
        platform("com.google.firebase:firebase-bom:34.19.0")
    )

    // Pendaftaran dan login pengguna.
    implementation("com.google.firebase:firebase-auth")

    // Menyimpan dan membaca data aplikasi.
    implementation("com.google.firebase:firebase-database")

    // Membuat QR untuk akses feeder simulasi.
    implementation("com.google.zxing:core:3.5.3")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}