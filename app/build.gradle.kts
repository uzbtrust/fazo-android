import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

val appVersion = Properties().apply { rootProject.file("version.properties").inputStream().use(::load) }

/*
 * Release signing. CI passes the keystore through environment variables (GitHub Actions secrets); on the owner's Mac
 * the same values live in ~/.fazo-keys/fazo-android.properties. Nothing secret is stored in this repository.
 * Without either, release builds are unsigned (CI's release job refuses to publish them).
 */
data class Signing(val storeFile: File, val storePassword: String, val keyAlias: String, val keyPassword: String)

val releaseSigning: Signing? = run {
    val env = providers.environmentVariable("FAZO_KEYSTORE_FILE").orNull
    if (env != null) {
        return@run Signing(
            file(env),
            providers.environmentVariable("FAZO_KEYSTORE_PASSWORD").get(),
            providers.environmentVariable("FAZO_KEY_ALIAS").get(),
            providers.environmentVariable("FAZO_KEY_PASSWORD").get(),
        )
    }
    val local = File(System.getProperty("user.home"), ".fazo-keys/fazo-android.properties")
    if (!local.isFile) return@run null
    val p = Properties().apply { local.inputStream().use(::load) }
    Signing(
        File(local.parentFile, p.getProperty("storeFile")),
        p.getProperty("storePassword"),
        p.getProperty("keyAlias"),
        p.getProperty("keyPassword"),
    )
}

android {
    namespace = "uz.fazo.task"
    compileSdk = 37

    defaultConfig {
        applicationId = "uz.fazo.task"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")

        buildConfigField("String", "HOME_URL", "\"https://fazo-task.vercel.app/\"")
        buildConfigField(
            "String",
            "UPDATE_URL",
            "\"https://github.com/uzbtrust/fazo-android/releases/latest/download/version.json\"",
        )
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = releaseSigning.storeFile
                storePassword = releaseSigning.storePassword
                keyAlias = releaseSigning.keyAlias
                keyPassword = releaseSigning.keyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // Debug and release install side by side; only debug accepts a dev URL (see README).
            applicationIdSuffix = ".debug"
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        // New library versions appear weekly; CI should not fail because of that.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    // The APK is not distributed through Google Play: no encrypted dependency report inside it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.swiperefreshlayout)

    testImplementation(libs.junit)
    testImplementation(libs.json)
}
