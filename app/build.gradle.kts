import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val signatureFile = File(
    System.getenv("PATTERNCAST_SIGNATURE") ?: "${System.getProperty("user.home")}/.patterncast",
    "signature.properties",
)

android {
    namespace = "com.patterncast.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.patterncast.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.0.2"
    }
    // Clé de publication, hors du dépôt (voir scripts/creer-cle.sh). Sans elle, la version debug
    // garde la clé debug et l'APK de publication sort non signé.
    val publication = signatureFile.takeIf { it.isFile }?.let { source ->
        val values = Properties().apply { source.reader().use { load(it) } }
        signingConfigs.create("publication") {
            storeFile = file(values.getProperty("storeFile"))
            storePassword = values.getProperty("password")
            keyAlias = values.getProperty("keyAlias")
            keyPassword = values.getProperty("password")
        }
    }
    buildTypes {
        // Même clé pour les deux : l'une s'installe par-dessus l'autre sans perdre les réglages.
        debug { publication?.let { signingConfig = it } }
        release { signingConfig = publication }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}