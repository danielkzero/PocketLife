import org.gradle.api.tasks.Copy

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val generatedPetResources = layout.buildDirectory.dir("generated/pet-resources")
val syncPetAppIcon = tasks.register<Copy>("syncPetAppIcon") {
    from(layout.projectDirectory.file("../../sprites/nascimento/birth_00.png"))
    into(generatedPetResources.map { it.dir("drawable-nodpi") })
    rename { "app_icon.png" }
}

android {
    namespace = "com.danikzero.pocketlife"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.danikzero.pocketlife"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }
    sourceSets.getByName("main") {
        assets.srcDir(layout.projectDirectory.dir("../../sprites"))
        res.srcDir(generatedPetResources)
    }
    sourceSets.getByName("androidTest") {
        assets.srcDir(layout.projectDirectory.dir("schemas"))
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    kotlin { jvmToolchain(21) }
}

tasks.named("preBuild").configure { dependsOn(syncPetAppIcon) }

dependencies {
    implementation(project(":engine"))
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.serialization.core)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.room.testing)
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }
