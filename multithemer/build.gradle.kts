import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jreleaser.model.Active
import java.util.Properties

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.jreleaser)
    id("maven-publish")
    id("signing")
}

kotlin {
    explicitApi()
}

android {
    namespace = "com.ministren.multithemer"
    compileSdk = 37

    defaultConfig {
        minSdk = 23
    }

    androidResources.enable = true
    buildFeatures {
        buildConfig = true
        viewBinding = true
    }

    buildTypes {
        release {
            // The optimization {} DSL only covers application build types, so the library
            // build keeps using the legacy switch. Build-time keep rules stay in
            // proguard-rules.pro: in a library module the keepRules source set is
            // packaged as consumer rules, which must not carry build-only keeps.
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    publishing {
        singleVariant("release") {
            withSourcesJar()
            withJavadocJar()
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
        freeCompilerArgs.addAll(
            "-Xstring-concat=inline",
            "-Xannotation-default-target=param-property"
        )
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.preference.ktx)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.recyclerview)
    implementation(libs.material)
}

private val buildProperties: Properties =
    Properties().apply {
        rootProject.file("build.properties").inputStream().use { load(it) }
    }
version = buildProperties.getProperty("VERSION_NAME")
description = buildProperties.getProperty("POM_DESCRIPTION")

publishing {
    publications {
        create<MavenPublication>("release") {
            groupId = buildProperties.getProperty("GROUP")
            artifactId = buildProperties.getProperty("POM_ARTIFACT_ID")

            pom {
                name.set(buildProperties.getProperty("POM_NAME"))
                description.set(buildProperties.getProperty("POM_DESCRIPTION"))
                url.set("https://github.com/Mini-Stren/MultiThemer")

                issueManagement {
                    url.set("https://github.com/Mini-Stren/MultiThemer/issues")
                }

                scm {
                    url.set("https://github.com/Mini-Stren/MultiThemer")
                    connection.set("scm:git://github.com/Mini-Stren/MultiThemer.git")
                    developerConnection.set("scm:git://github.com/Mini-Stren/MultiThemer.git")
                }

                licenses {
                    license {
                        name.set("The Apache Software License, Version 2.0")
                        url.set("http://www.apache.org/licenses/LICENSE-2.0.txt")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        id.set("Mini-Stren")
                        name.set("Dmitry Koryakin")
                        email.set("mesonministren@gmail.com")
                    }
                }

                afterEvaluate {
                    from(components["release"])
                    withXml {
                        asNode()
                            .appendNode("build")
                            .appendNode("plugins")
                            .appendNode("plugin")
                            .apply {
                                appendNode("groupId", "com.simpligility.maven.plugins")
                                appendNode("artifactId", "android-maven-plugin")
                                appendNode("version", "4.6.0")
                                appendNode("extensions", "true")
                            }
                    }
                }
            }
        }
    }
    repositories {
        maven {
            setUrl(layout.buildDirectory.dir("staging-deploy"))
        }
    }
}

jreleaser {
    environment {
        variables.set(File("jreleaser.toml"))
    }
    project {
        inceptionYear = "2025"
        author("Mini-Stren")
    }
    gitRootSearch = true
    signing {
        active = Active.ALWAYS
        armored = true
        verify = true
    }
    release {
        github {
            skipRelease = true
            skipTag = true
        }
    }
    deploy {
        maven {
            mavenCentral.create("sonatype") {
                active = Active.ALWAYS
                url = "https://central.sonatype.com/api/v1/publisher"
                stagingRepository(layout.buildDirectory.dir("staging-deploy").get().toString())
                setAuthorization("Basic")
                sign = true
                checksums = true
                sourceJar = true
                javadocJar = true
                retryDelay = 60
            }
        }
    }
}
