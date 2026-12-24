plugins {
    alias(libs.plugins.android.library)
    `maven-publish`
}

android {
    namespace = "com.maxint.orca"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        minSdk = 24

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // AGP records the library's compileSdk as the minimum for apps that
        // use it; orca only calls Play Billing, so apps on older SDKs work.
        aarMetadata {
            minCompileSdk = 34
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    // JitPack and other Maven consumers get the release AAR with sources.
    publishing {
        singleVariant("release") {
            withSourcesJar()
        }
    }
}

publishing {
    publications {
        register<MavenPublication>("release") {
            groupId = "com.github.maxint-app"
            artifactId = "orca-android"
            version = providers.gradleProperty("orcaVersion").getOrElse("main-SNAPSHOT")
            afterEvaluate { from(components["release"]) }
        }
    }
}

dependencies {
    implementation(libs.billing)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.moshi)
    implementation(libs.moshi.kotlin)
    implementation(libs.retrofit)
    implementation(libs.retrofit.moshi.converter)
    implementation(libs.retrofit.scalars.converter)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    // Play Billing's Purchase and BillingFlowParams run on real Android classes.
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.junit)
}