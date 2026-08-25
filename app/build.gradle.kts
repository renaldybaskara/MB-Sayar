plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.mbsayar.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.mbsayar.app"
        minSdk = 29
        targetSdk = 37
        versionCode = 1
        versionName = "1.1.26"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
}

// Renames the built APK from the generic "app-<buildType>.apk" to
// "MB-Sayar-<versionName>-<buildType>.apk" by copying it under a
// friendlier name right after each assemble task finishes. Done via a
// plain Gradle task wired in afterEvaluate (once AGP has registered its
// own tasks) rather than AGP's variant-output rename API, which has
// changed across AGP versions (applicationVariants was removed in AGP 9).
afterEvaluate {
    listOf("Debug", "Release").forEach { buildTypeName ->
        val buildTypeLower = buildTypeName.lowercase()
        val assembleTaskName = "assemble$buildTypeName"
        if (tasks.findByName(assembleTaskName) != null) {
            val renameTask = tasks.register("renameApk$buildTypeName") {
                doLast {
                    val apkDir = layout.buildDirectory.dir("outputs/apk/$buildTypeLower").get().asFile
                    val builtApk = apkDir.listFiles()?.firstOrNull { it.name.endsWith(".apk") }
                    if (builtApk != null) {
                        val renamed = File(apkDir, "MB-Sayar-${android.defaultConfig.versionName}-$buildTypeLower.apk")
                        builtApk.copyTo(renamed, overwrite = true)
                    }
                }
            }
            tasks.named(assembleTaskName).configure {
                finalizedBy(renameTask)
            }
        }
    }
}

dependencies {
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.ui)
    implementation(libs.ui.graphics)
    implementation(libs.ui.tooling.preview)
    implementation(libs.material3)
    implementation(libs.material.icons.core)
    implementation(libs.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.room.testing)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ui.test.junit4)

    debugImplementation(libs.ui.tooling)
    debugImplementation(libs.ui.test.manifest)
}
