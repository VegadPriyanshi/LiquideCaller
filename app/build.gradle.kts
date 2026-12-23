plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.liquidcaller.app"

    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.liquidcaller.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {

        debug {

            resValue(
                "string",
                "admob_banner_id",
                "ca-app-pub-3940256099942544/9214589741"
            )

            resValue(
                "string",
                "admob_interstitial_id",
                "ca-app-pub-3940256099942544/1033173712"
            )
            resValue(
                "string",
                "admob_onboarding_interstitial_id",
                "ca-app-pub-3940256099942544/1033173712"
            )

            resValue(
                "string",
                "admob_onboarding_full_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_onboarding_native_1_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_onboarding_native_4_id",
                "ca-app-pub-3940256099942544/2247696110"
            )
            resValue("string",
                "template_interstitial",
                "ca-app-pub-3940256099942544/1033173712"
            )

            resValue(
                "string",
                "admob_contacts_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_incoming_call_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )
        }

        release {

            isMinifyEnabled = false

            resValue(
                "string",
                "admob_banner_id",
                "ca-app-pub-3940256099942544/9214589741"
            )

            resValue(
                "string",
                "admob_interstitial_id",
                "ca-app-pub-3940256099942544/1033173712"
            )

            resValue(
                "string",
                "admob_onboarding_interstitial_id",
                "ca-app-pub-3940256099942544/1033173712"
            )

            resValue(
                "string",
                "admob_onboarding_full_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_onboarding_native_1_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_onboarding_native_4_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue("string",
                "template_interstitial",
                "ca-app-pub-3940256099942544/1033173712"
            )

            resValue(
                "string",
                "admob_contacts_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            resValue(
                "string",
                "admob_incoming_call_native_id",
                "ca-app-pub-3940256099942544/2247696110"
            )

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        viewBinding = true
        resValues = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    // Android Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)

    // Material UI
    implementation(libs.material)

    // Layout
    implementation(libs.androidx.constraintlayout)
    implementation("androidx.recyclerview:recyclerview:1.4.0")
    implementation("androidx.cardview:cardview:1.0.0")

    // Online Wallpaper Image Loading + Caching
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Lottie Animated Icons
    implementation("com.airbnb.android:lottie:6.6.7")

    // Image Crop Editor
    implementation("com.github.yalantis:ucrop:2.2.11")

    // Android Splash Screen
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Google Mobile Ads SDK
    implementation("com.google.android.gms:play-services-ads:25.5.0")

    // Onboarding ViewPager
    implementation("androidx.viewpager2:viewpager2:1.1.0")

    // Facebook Shimmer Effect
    implementation("com.facebook.shimmer:shimmer:0.5.0")

    // Firebase Remote Config
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-config")
}
