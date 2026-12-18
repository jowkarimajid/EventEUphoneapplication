plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Release configuration comes from Gradle properties (for example ~/.gradle/gradle.properties or
// -P flags), never from files committed to the repository. Google's public AdMob test IDs are
// the defaults so that development builds can never serve live ads.
fun prop(name: String, default: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: default

// Google's public AdMob test IDs: https://developers.google.com/admob/android/test-ads
val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"
val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

/** Ad configuration for one build type. A blank native unit makes feeds use banners instead. */
fun com.android.build.api.dsl.ApplicationBuildType.adUnits(
    appId: String,
    banner: String,
    native: String,
    interstitial: String,
    rewarded: String,
) {
    manifestPlaceholders["admobAppId"] = appId
    buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$banner\"")
    buildConfigField("String", "ADMOB_NATIVE_UNIT_ID", "\"$native\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_UNIT_ID", "\"$interstitial\"")
    buildConfigField("String", "ADMOB_REWARDED_UNIT_ID", "\"$rewarded\"")
}

android {
    namespace = "online.eventeu.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "online.eventeu.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Web OAuth client of the "eventeu" Google Cloud project, used as the server client ID for
        // Google Sign-In. A client ID is public; its secret is never part of the app.
        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"${prop("eventeu.googleServerClientId", "887907974698-g6g6s4pvdme7tvsl1aa9q9s5g7d10ebo.apps.googleusercontent.com")}\"")
        buildConfigField("String", "API_BASE_URL", "\"${prop("eventeu.apiBaseUrl", "https://eventeu.online")}\"")

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
            arg("room.generateKotlin", "true")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Local backend from the Android emulator: -Peventeu.apiBaseUrl=http://10.0.2.2:8080
            // Debug builds always use Google's public test units: AdMob forbids loading live ads
            // on a developer's own device.
            adUnits(
                appId = TEST_APP_ID,
                banner = TEST_BANNER,
                native = TEST_NATIVE,
                interstitial = TEST_INTERSTITIAL,
                rewarded = TEST_REWARDED,
            )
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // EventEU's own AdMob units. Unit IDs are public (they ship inside every APK), so they live
            // here; each can still be overridden with a Gradle property.
            adUnits(
                appId = prop("eventeu.admobAppId", "ca-app-pub-3994187681552110~6132220423"),
                banner = prop("eventeu.admobBannerUnitId", "ca-app-pub-3994187681552110/7510423264"),
                native = prop("eventeu.admobNativeUnitId", ""),
                interstitial = prop("eventeu.admobInterstitialUnitId", "ca-app-pub-3994187681552110/3666226225"),
                rewarded = prop("eventeu.admobRewardedUnitId", "ca-app-pub-3994187681552110/8726981216"),
            )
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
    androidResources {
        generateLocaleConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.work.runtime)
    implementation(libs.datastore.preferences)

    implementation(libs.androidx.credman)
    implementation(libs.androidx.credman.play)
    implementation(libs.googleid)

    implementation(libs.mlkit.translate)
    implementation(libs.mlkit.language.id)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.maplibre)

    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.exifinterface)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation("androidx.room:room-testing:2.8.4")
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
