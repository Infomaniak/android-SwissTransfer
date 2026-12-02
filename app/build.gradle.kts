/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2025 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
import io.sentry.android.gradle.extensions.InstrumentationFeature
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties
import kotlin.enums.enumEntries

/**
 * Don't change the order in this `plugins` block, it will mess things up.
 */
plugins {
    alias(core.plugins.android.application)
    alias(core.plugins.dagger.hilt)
    alias(core.plugins.compose.compiler)
    alias(core.plugins.ksp)
    alias(core.plugins.sentry.plugin)
    kotlin("plugin.parcelize")
    kotlin("plugin.serialization") version core.versions.kotlin
}

val appCompileSdk = rootProject.extra["appCompileSdk"] as Int
val appMinSdk = rootProject.extra["appMinSdk"] as Int
val javaVersion = rootProject.extra["javaVersion"] as JavaVersion

android {
    namespace = "com.infomaniak.swisstransfer"
    compileSdk = appCompileSdk

    // Those urls are duplicated with the ones we have in KMP so don't forget to change them also in KMP
    val preprodHost = "swisstransfer-legacy.preprod.dev.infomaniak.ch"
    val preprodHostV2 = "swisstransfer.preprod.dev.infomaniak.ch"
    val prodHost = "www.swisstransfer.com"
    val prodHostV2 = "swisstransfer.infomaniak.com"

    defaultConfig {
        applicationId = "com.infomaniak.swisstransfer"
        minSdk = appMinSdk
        targetSdk = appCompileSdk
        versionCode = 2_01_000_02
        versionName = "2.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        resValue("string", "preprod_host", preprodHost)
        resValue("string", "preprod_host_v2", preprodHostV2)
        resValue("string", "prod_host", prodHost)
        resValue("string", "prod_host_v2", prodHostV2)

        buildConfigField("String", "GITHUB_REPO_URL", "\"https://github.com/Infomaniak/android-SwissTransfer\"")
        buildConfigField("String", "CLIENT_ID", "\"17EE3471-9843-4FB9-AD95-CB8C41BAD624\"")

        missingDimensionStrategy(dimension = "distribution", requestedValue = "standard")

        androidResources {
            localeFilters += listOf("da", "de", "el", "en", "es", "fi", "fr", "it", "nb", "nl", "pl", "pt", "sv")
            generateLocaleConfig = true
        }
    }

    val debugSigningConfig = signingConfigs.getByName("debug") {
        storeFile = rootProject.file("debug.keystore")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            applicationIdSuffix = ".debug"
            signingConfig = debugSigningConfig
        }
    }
    androidComponents.onVariants { variant ->
        if (variant.buildType == "release") return@onVariants
        variant.outputs.forEach { output ->
            // Pin the versionCode to 1 for all non-release variants,
            // to avoid the issue where we have to reinstall the app
            // after checking out an older branch because
            // the versionCode is lower than the one installed.
            output.versionCode = 1
        }
    }

    productFlavors {
        // Remember to update the command to build the app in android.yml to build the new flavor when you add a new flavor here
        create("preprod") {
            applicationIdSuffix = ".preprod"
            buildConfigField("String", "BASE_URL", "\"https://$preprodHost\"")
            buildConfigField("String", "BASE_URL_V2", "\"https://$preprodHostV2\"")
        }
        create("prod") {
            buildConfigField("String", "BASE_URL", "\"https://$prodHost\"")
            buildConfigField("String", "BASE_URL_V2", "\"https://$prodHostV2\"")
            isDefault = true
        }
    }

    buildFeatures {
        flavorDimensions += "env"
        buildConfig = true
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = javaVersion
        targetCompatibility = javaVersion
    }

    buildFeatures {
        compose = true
        resValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}


kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.valueOf("JVM_${javaVersion.name.substringAfter("VERSION_")}")
    }
}

base {
    archivesName = "swisstransfer-${android.defaultConfig.versionName} (${android.defaultConfig.versionCode})"
}

val isRelease = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }

val envProperties = rootProject.file("env.properties")
    .takeIf { it.exists() }
    ?.let { file -> Properties().also { props -> file.reader().use(props::load) } }

val sentryAuthToken = envProperties?.getProperty("sentryAuthToken")
    .takeUnless { it.isNullOrBlank() }
    ?: if (isRelease) error("The `sentryAuthToken` property in `env.properties` must be specified (see `env.example.properties`).") else ""

configurations.configureEach {
    // The Matomo SDK logs network issues to Timber, and the Sentry plugin detects the Timber dependency,
    // and adds its integration, which generates noise.
    // Since we're not using Timber for anything else, it's safe to completely disabled it,
    // as specified in Sentry's documentation: https://docs.sentry.io/platforms/android/integrations/timber/#disable
    exclude(group = "io.sentry", module = "sentry-android-timber")
}

sentry {
    autoInstallation.sentryVersion.set(core.versions.sentry)
    tracingInstrumentation {
        // Sentry SQLite integration is incompatible with Room 2.7 / BundledSQLiteConnection prepared statement caching,
        // plus we are not using it.
        features.set(enumEntries<InstrumentationFeature>() - InstrumentationFeature.DATABASE)
    }
    org = "sentry"
    projectName = "swisstransfer-android"
    authToken = sentryAuthToken
    url = "https://sentry-mobile.infomaniak.com"
    includeDependenciesReport = false
    includeSourceContext = isRelease

    // Enables or disables the automatic upload of mapping files during a build.
    // If you disable this, you'll need to manually upload the mapping files with sentry-cli when you do a release.
    // Default is enabled.
    autoUploadProguardMapping = true

    // Disables or enables the automatic configuration of Native Symbols for Sentry.
    // This executes sentry-cli automatically so you don't need to do it manually.
    // Default is disabled.
    uploadNativeSymbols = isRelease

    // Does or doesn't include the source code of native code for Sentry.
    // This executes sentry-cli with the --include-sources param. automatically so you don't need to do it manually.
    // Default is disabled.
    includeNativeSources = isRelease
}

dependencies {
    implementation(core.infomaniak.core.appintegrity)
    implementation(core.infomaniak.core.auth)
    implementation(core.infomaniak.core.avatar)
    implementation(core.infomaniak.core.common)
    implementation(core.infomaniak.core.crossapplogin.front)
    implementation(core.infomaniak.core.filetypes)
    implementation(core.infomaniak.core.file)
    implementation(core.infomaniak.core.inappreview)
    implementation(core.infomaniak.core.inappupdate)
    implementation(core.infomaniak.core.ksuite.myksuite)
    implementation(core.infomaniak.core.matomo)
    implementation(core.infomaniak.core.network)
    implementation(core.infomaniak.core.network.ktor)
    implementation(core.infomaniak.core.notifications)
    implementation(core.infomaniak.core.onboarding)
    implementation(core.infomaniak.core.sentry)
    implementation(core.infomaniak.core.sharedvalues)
    implementation(core.infomaniak.core.thumbnails)
    implementation(core.infomaniak.core.ui.compose.accountbottomsheet)
    implementation(core.infomaniak.core.ui.compose.basicbutton)
    implementation(core.infomaniak.core.ui.compose.basics)
    implementation(core.infomaniak.core.ui.compose.bottomstickybuttonscaffolds)
    implementation(core.infomaniak.core.ui.compose.margin)
    implementation(core.infomaniak.core.ui.compose.preview)
    implementation(core.infomaniak.core.ui.compose.theme)
    implementation(core.infomaniak.core.webview)
    implementation(core.infomaniak.core.permissionmanager)

    implementation(kotlin("reflect"))

    implementation(core.androidx.core.ktx)
    implementation(core.androidx.lifecycle.runtime.ktx)

    // Compose
    implementation(core.activity.compose)
    implementation(platform(core.compose.bom))
    implementation(core.compose.foundation) // TODO: To be removed when compose 1.8.0 is stable
    implementation(core.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(core.compose.material3)
    implementation(libs.compose.material3.adaptative.navigation)
    implementation(core.navigation.compose)
    implementation(libs.androidx.constraintlayout.compose)

    implementation(libs.accompanist.permissions)

    implementation(core.androidx.adaptive)
    implementation(core.androidx.adaptive.layout)
    implementation(core.androidx.adaptive.navigation)

    coreLibraryDesugaring(libs.desugar.jdk)

    implementation(libs.swisstransfer.core)
    implementation(libs.swisstransfer.network)
    implementation(libs.swisstransfer.database)
    implementation(libs.swisstransfer.upload)

    implementation(core.coil.compose)
    implementation(core.coil.video)
    implementation(libs.qrose)

    // Compose preview tools
    implementation(core.compose.ui.tooling.preview)
    debugImplementation(core.compose.ui.tooling)

    // Hilt
    implementation(core.hilt.android)
    implementation(core.hilt.work)
    ksp(core.hilt.compiler)
    ksp(core.hilt.androidx.compiler)
    implementation(core.hilt.navigation.compose)

    // Others
    implementation(libs.androidx.core.splashscreen)
    implementation(core.androidx.datastore.preferences)
    implementation(core.lottie.compose)
    implementation(core.androidx.work.runtime.ktx)
    implementation(core.kotlinx.serialization.json)
    implementation(core.splitties.toast)
    implementation(core.splitties.preferences)
    implementation(core.okhttp)

    // Test
    testImplementation(core.junit)
    androidTestImplementation(core.androidx.junit)
    androidTestImplementation(platform(core.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}
