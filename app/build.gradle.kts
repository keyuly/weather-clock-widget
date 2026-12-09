plugins {
    id("com.android.application")
}

android {
    namespace = "com.workbuddy.weatherclock"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.workbuddy.weatherclock"
        minSdk = 26
        targetSdk = 37
        versionCode = 11
        versionName = "1.0.10"
    }

    signingConfigs {
        // Release builds are signed with a real keystore when the following env vars are set:
        // WC_KEYSTORE_PATH, WC_KEYSTORE_PASSWORD, WC_KEY_ALIAS, WC_KEY_PASSWORD.
        // Otherwise the standard debug keystore is used so anybody can build an installable APK.
        val ksPath = System.getenv("WC_KEYSTORE_PATH")
        val ksPassword = System.getenv("WC_KEYSTORE_PASSWORD")
        val keyAlias = System.getenv("WC_KEY_ALIAS") ?: "weatherclock"
        val keyPassword = System.getenv("WC_KEY_PASSWORD") ?: ksPassword
        if (!ksPath.isNullOrEmpty() && !ksPassword.isNullOrEmpty()) {
            create("release") {
                storeFile = file(ksPath)
                storePassword = ksPassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (signingConfigs.findByName("release") != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// AGP's built-in Kotlin compiler adds its output dir to unit tests even when there are no
// Kotlin test sources. Point test discovery at the javac output so the Java JUnit tests load.
tasks.withType<Test>().configureEach {
    val variant = name.removePrefix("test").removeSuffix("UnitTest")
    val capitalized = variant.replaceFirstChar { it.uppercaseChar() }
    testClassesDirs = files(
        layout.buildDirectory.dir(
            "intermediates/javac/${variant}UnitTest/compile${capitalized}UnitTestJavaWithJavac/classes"
        )
    )
}

dependencies {
    implementation("cn.6tail:lunar:1.7.8")
    testImplementation("junit:junit:4.13.2")
}
