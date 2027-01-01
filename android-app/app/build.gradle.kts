import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android") version "2.49"
    id("com.google.devtools.ksp")
    id("com.google.gms.google-services")
    id("com.google.firebase.appdistribution")
    // id("com.google.firebase.crashlytics")  // Optional - enable if memory allows
}

android {
    namespace = "com.yadadristay"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.yadadristay"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "1.0.9"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    // Firebase App Distribution configuration
    firebaseAppDistribution {
        appId = "1:318963730005:android:01adbfe38b0075d90036dc"
        releaseNotes = "Debug build for testing"
    }

    // Release signing: the keystore and its passwords stay out of version control
    // (see keystore.properties in .gitignore). Without it a release build is unsigned.
    val keystorePropsFile = rootProject.file("keystore.properties")
    val keystoreProps = Properties().apply {
        if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
    }

    signingConfigs {
        create("release") {
            if (keystorePropsFile.exists()) {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePropsFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // The production API must be served over TLS.
            manifestPlaceholders["cleartextTraffic"] = "false"
        }
        debug {
            isDebuggable = true
            // Local development backend runs on plain HTTP.
            manifestPlaceholders["cleartextTraffic"] = "true"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-opt-in=kotlin.RequiresOptIn", "-P", "plugin:androidx.compose.compiler.plugins.kotlin:suppressKotlinVersionCompatibilityCheck=1.9.20")
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }

    buildFeatures {
        compose = true
        viewBinding = true
    }

    // Resolve dependency conflicts for espresso-core
    configurations.all {
        resolutionStrategy {
            force("androidx.test.espresso:espresso-core:3.5.1")
            force("androidx.test:runner:1.5.2")
            force("androidx.test:rules:1.5.0")
        }
    }
}

// The screens use hardcoded string ids (StringResIds.kt). Adding any resource can move
// them, so the build compares the constants with the merged R.txt and fails on a drift.
val checkStringResIds by tasks.registering {
    group = "verification"
    description = "Fails when StringResIds.kt does not match the merged resources."

    doLast {
        val rTxt = listOf(
            layout.buildDirectory.file("intermediates/runtime_symbol_list/release/processReleaseResources/R.txt").get().asFile,
            layout.buildDirectory.file("intermediates/runtime_symbol_list/debug/processDebugResources/R.txt").get().asFile
        ).firstOrNull { it.exists() }
        if (rTxt == null) {
            logger.warn("checkStringResIds: no merged R.txt yet, check skipped")
            return@doLast
        }

        val idsFile = rootProject.file("ui/src/main/java/com/yadadristay/presentation/components/StringResIds.kt")
        val merged = Regex("""int string (\w+) (0x[0-9A-Fa-f]{8})""")
            .findAll(rTxt.readText())
            .associate { it.groupValues[1] to it.groupValues[2].lowercase() }

        val constants = Regex("""const val (\w+) = (0x[0-9A-Fa-f]{8})""")
            .findAll(idsFile.readText())
            .toList()

        val drifts = constants.mapNotNull { match ->
            val name = match.groupValues[1]
            val expected = merged[name] ?: return@mapNotNull "$name: not in R.txt"
            val current = match.groupValues[2].lowercase()
            if (current != expected) "$name: has $current, should be $expected" else null
        }

        if (drifts.isNotEmpty()) {
            throw GradleException(
                "StringResIds.kt is out of date: ${drifts.size} of ${constants.size} ids drifted.\n" +
                    drifts.take(10).joinToString("\n") +
                    "\n\nRun 'python refresh_str_ids.py' in android-app/ and build again."
            )
        }
        logger.lifecycle("checkStringResIds: ${constants.size} ids match the resources")
    }
}

// The constants are checked after the resources are merged, and before the APK is packed.
tasks.matching { it.name == "assembleRelease" || it.name == "assembleDebug" }.configureEach {
    dependsOn(checkStringResIds)
}
checkStringResIds {
    mustRunAfter("processReleaseResources", "processDebugResources")
}

dependencies {
    // Core Android
    val coreKtx = "1.13.1"
    val lifecycle = "2.7.0"
    val activity = "1.9.0"
    val fragment = "1.6.2"

    implementation("androidx.core:core-ktx:$coreKtx")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:$lifecycle")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:$lifecycle")
    implementation("androidx.activity:activity-compose:$activity")
    implementation("androidx.fragment:fragment-ktx:$fragment")

    // Splash Screen
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Material Components (for XML themes)
    val materialVersion = "1.12.0"
    implementation("com.google.android.material:material:$materialVersion")

    // Compose BOM - use version compatible with Kotlin 1.9.20
    val composeBom = platform("androidx.compose:compose-bom:2024.08.00")
    implementation(composeBom)
    // Core Compose
    implementation("androidx.compose.runtime:runtime")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-text")
    implementation("androidx.compose.ui:ui-unit")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.foundation:foundation-layout")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.runtime:runtime-livedata")
    implementation("androidx.compose.runtime:runtime-rxjava2")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test")

    // Navigation
    val navVersion = "2.7.6"
    implementation("androidx.navigation:navigation-compose:$navVersion")
    implementation("androidx.navigation:navigation-fragment-ktx:$navVersion")

    // Hilt Navigation Compose (for hiltViewModel())
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Coil Image Loading
    val coilVersion = "2.6.0"
    implementation("io.coil-kt:coil-compose:$coilVersion")

    // Accompanist (for system UI controller, permissions, etc.)
    val accompanistVersion = "0.32.0"
    implementation("com.google.accompanist:accompanist-systemuicontroller:$accompanistVersion")
    implementation("com.google.accompanist:accompanist-permissions:$accompanistVersion")

    // Razorpay checkout: MainActivity receives the payment result
    implementation("com.razorpay:checkout:1.6.40")

    // Core module (contains ViewModels, Repositories, UseCases, etc.)
    implementation(project(":core"))

    // UI module (contains Compose screens)
    implementation(project(":ui"))

    // Firebase
    val firebaseBom = platform("com.google.firebase:firebase-bom:32.8.0")
    implementation(firebaseBom)
    implementation("com.google.firebase:firebase-analytics-ktx")
    // implementation("com.google.firebase:firebase-crashlytics-ktx")  // Optional - enable if memory allows

    // Hilt & KSP dependencies for app module (Application, MainActivity)
    val hiltVersion = "2.49"
    val daggerVersion = "2.49"
    implementation("com.google.dagger:hilt-android:$hiltVersion")
    implementation("com.google.dagger:dagger:$daggerVersion")
    ksp("com.google.dagger:hilt-compiler:$hiltVersion")

    // Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.11.0")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    testImplementation("com.nhaarman.mockitokotlin2:mockito-kotlin:2.2.0")
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("org.mockito:mockito-core:5.11.0")
    androidTestImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    androidTestImplementation("androidx.arch.core:core-testing:2.2.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
}