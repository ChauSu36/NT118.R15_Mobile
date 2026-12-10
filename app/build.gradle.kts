plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.bookingmovietickets"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.bookingmovietickets"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor("com.github.bumptech.glide:compiler:4.16.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    // Bản đồ MapLibre mã nguồn mở (thay thế Mapbox, không cần token)
    implementation("org.maplibre.gl:android-sdk:13.6.1")
    // Lấy tọa độ GPS của người dùng
    implementation("com.google.android.gms:play-services-location:21.3.0")
    // WorkManager kiểm tra voucher ngầm định kỳ ngay cả khi tắt app
    implementation("androidx.work:work-runtime:2.9.0")
    // ZXing sinh mã QR VietQR từ chuỗi payOS
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}
