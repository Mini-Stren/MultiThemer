// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    dependencies {
        // AGP's SDK repository loader relies on the JAXB RI (com.android.tools:repository),
        // which needs the javax.activation classes. Since AGP 9.0 they are no longer pulled
        // in transitively, so they must be declared explicitly here.
        classpath(libs.javax.activation)

        // Built-in Kotlin ships a default Kotlin Gradle plugin; declare the newer version
        // explicitly to use it instead of the bundled one.
        classpath(libs.kotlinGradlePlugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.jreleaser) apply false
}
