import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.ministren.demoapp.multithemer"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.ministren.demoapp.multithemer"
        minSdk = 23
        targetSdk = 37

        val buildProperties = loadBuildProperties()
        versionCode = buildProperties.getProperty("VERSION_CODE").toInt()
        versionName = buildProperties.getProperty("VERSION_NAME")
    }

    buildFeatures {
        viewBinding = true
    }

    signingConfigs {
        create("release") {
            storeFile = file("keystore.jks")
            storePassword = getValueFromEnvOrLocalProperties("SIGNING_STORE_PASSWORD")
            keyAlias = getValueFromEnvOrLocalProperties("SIGNING_KEY_ALIAS")
            keyPassword = getValueFromEnvOrLocalProperties("SIGNING_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
        jvmToolchain {
            languageVersion.set(JavaLanguageVersion.of(17))
            vendor.set(JvmVendorSpec.ADOPTIUM)
            implementation.set(JvmImplementation.VENDOR_SPECIFIC)
        }
    }
}

dependencies {
    implementation(project(":multithemer"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.coordinatorlayout)
    implementation(libs.androidx.viewpager2)
    implementation(libs.material)
    implementation(libs.androidbroadcast.vbpd)
}

private fun loadBuildProperties(): Properties =
    Properties().apply {
        rootProject.file("build.properties").inputStream().use { load(it) }
    }

private fun getValueFromEnvOrLocalProperties(
    envKeyName: String,
    localPropertiesKeyName: String = envKeyName,
): String? {
    return System.getenv(envKeyName)
        ?: gradleLocalProperties(rootDir, providers).getProperty(localPropertiesKeyName)
}
