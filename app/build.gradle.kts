import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

fun prop(name: String, default: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: default

// CI may provide the same stable debug keystore used by the registered Google OAuth client.
// Local builds keep using the standard Android debug keystore when these variables are absent.
val ciDebugKeystorePath = System.getenv("EVENTEU_DEBUG_KEYSTORE_PATH")

// Google Play upload key: a properties file outside the repository with storeFile, storePassword,
// keyAlias and keyPassword. Without it the release bundle is built unsigned.
val uploadKey = System.getenv("EVENTEU_UPLOAD_KEY_PROPERTIES")?.takeIf { it.isNotBlank() }?.let { path ->
    Properties().apply { file(path).inputStream().use { load(it) } }
}

// Google's public AdMob test IDs: https://developers.google.com/admob/android/test-ads
val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"
val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
val TEST_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
val TEST_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"

// mk's own AdMob units. In every list below EventEU's units come first; the lines after them are units of mk's
// other apps, added on mk's word (2027-01-02).
fun units(vararg ids: String) = ids.joinToString(",") { "ca-app-pub-3994187681552110/$it" }

// Each format takes one or more unit IDs, separated by commas; the app uses them in turn (AdRotation.kt).
fun com.android.build.api.dsl.ApplicationBuildType.adUnits(
    appId: String,
    banner: String,
    native: String,
    interstitial: String,
    rewarded: String,
    rewardedInterstitial: String,
    appOpen: String,
) {
    manifestPlaceholders["admobAppId"] = appId
    buildConfigField("String", "ADMOB_BANNER_UNIT_ID", "\"$banner\"")
    buildConfigField("String", "ADMOB_NATIVE_UNIT_ID", "\"$native\"")
    buildConfigField("String", "ADMOB_INTERSTITIAL_UNIT_ID", "\"$interstitial\"")
    buildConfigField("String", "ADMOB_REWARDED_UNIT_ID", "\"$rewarded\"")
    buildConfigField("String", "ADMOB_REWARDED_INTERSTITIAL_UNIT_ID", "\"$rewardedInterstitial\"")
    buildConfigField("String", "ADMOB_APP_OPEN_UNIT_ID", "\"$appOpen\"")
}

android {
    namespace = "online.eventeu.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "online.eventeu.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 18
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GOOGLE_SERVER_CLIENT_ID", "\"${prop("eventeu.googleServerClientId", "887907974698-g6g6s4pvdme7tvsl1aa9q9s5g7d10ebo.apps.googleusercontent.com")}\"")
        buildConfigField("String", "API_BASE_URL", "\"${prop("eventeu.apiBaseUrl", "https://eventeu.online")}\"")

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
            arg("room.generateKotlin", "true")
        }
    }

    if (!ciDebugKeystorePath.isNullOrBlank()) {
        signingConfigs {
            create("ciDebug") {
                storeFile = file(ciDebugKeystorePath)
                storePassword = System.getenv("EVENTEU_DEBUG_KEYSTORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("EVENTEU_DEBUG_KEY_ALIAS") ?: "AndroidDebugKey"
                keyPassword = System.getenv("EVENTEU_DEBUG_KEY_PASSWORD") ?: "android"
            }
        }
    }

    uploadKey?.let { key ->
        signingConfigs {
            create("upload") {
                storeFile = file(key.getProperty("storeFile"))
                storePassword = key.getProperty("storePassword")
                keyAlias = key.getProperty("keyAlias")
                keyPassword = key.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            if (!ciDebugKeystorePath.isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            adUnits(
                appId = TEST_APP_ID,
                banner = TEST_BANNER,
                native = TEST_NATIVE,
                interstitial = TEST_INTERSTITIAL,
                rewarded = TEST_REWARDED,
                rewardedInterstitial = TEST_REWARDED_INTERSTITIAL,
                appOpen = TEST_APP_OPEN,
            )
        }
        release {
            signingConfig = signingConfigs.findByName("upload")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            adUnits(
                appId = prop("eventeu.admobAppId", "ca-app-pub-3994187681552110~8857289798"),
                banner = prop(
                    "eventeu.admobBannerUnitId",
                    units(
                        "2894590050", "4091499537", "4918044785",
                        "9453838558", "4568965508", "1439617161", "8349262561", "3132118572", "2541106570",
                        "8192873568", "7510423264", "8577469649", "5951306307", "4112320496", "5375138532",
                        "3764126663", "6114957830",
                    ),
                ),
                native = prop(
                    "eventeu.admobNativeUnitId",
                    units(
                        "1273764504", "9897065413",
                        "3953411506", "2640329832", "7949185190",
                    ),
                ),
                interstitial = prop(
                    "eventeu.admobInterstitialUnitId",
                    units(
                        "2319398658", "4615305807",
                        "4536553792", "2991683623", "1678601956",
                    ),
                ),
                rewarded = prop(
                    "eventeu.admobRewardedUnitId",
                    units(
                        "3137656305", "1984759684",
                        "3682637122", "1056473787", "6971145445",
                    ),
                ),
                rewardedInterstitial = prop(
                    "eventeu.admobRewardedInterstitialUnitId",
                    units(
                        "2511446673", "7401929867",
                        "9365520281", "4928058150", "5549564206",
                    ),
                ),
                appOpen = prop(
                    "eventeu.admobAppOpenUnitId",
                    units(
                        "9511492966", "2786705469",
                        "6049568139", "7362649809", "7430310445",
                    ),
                ),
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
    debugImplementation(libs.compose.ui.test.manifest)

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
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation("androidx.room:room-testing:2.8.4")
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
