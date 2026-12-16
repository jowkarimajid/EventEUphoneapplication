plugins {
    kotlin("jvm") version "2.2.21"
    kotlin("plugin.serialization") version "2.2.21"
}

java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

// Compile the app's own API client sources, unchanged, plus tiny JVM stand-ins for the few
// Android classes they touch (android.util.Base64, Context, Keystore names, Room annotations).
sourceSets.main {
    kotlin.srcDir("../app/src/main/java")
    kotlin.include(
        "android/**",
        "androidx/**",
        "online/eventeu/app/data/api/**",
        "online/eventeu/app/data/auth/AuthInterceptor.kt",
        "online/eventeu/app/data/auth/Nonce.kt",
        "online/eventeu/app/data/auth/Session.kt",
        "online/eventeu/app/data/db/Entities.kt",
        "online/eventeu/app/data/db/Mapping.kt",
        "online/eventeu/app/ui/publish/Draft.kt",
    )
}

dependencies {
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

tasks.test {
    // EVENTEU_CONTRACT_URL=http://127.0.0.1:8080 points the tests at a running server started
    // with EVENTEU_DEV_LOGIN=true; without it the tests are skipped.
    environment("EVENTEU_CONTRACT_URL", System.getenv("EVENTEU_CONTRACT_URL") ?: "")
    outputs.upToDateWhen { false }
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = true
    }
}
