import java.util.Properties

plugins { alias(libs.plugins.android.application); alias(libs.plugins.kotlin.android); alias(libs.plugins.kotlin.compose); alias(libs.plugins.kotlin.serialization); alias(libs.plugins.ksp) }

val keystore = rootProject.file("keystore.properties").takeIf { it.exists() }?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }

android {
    namespace = "tn.monfrancais.intelligent"
    compileSdk = 36; ndkVersion = "28.2.13676358"
    externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
    defaultConfig {
        applicationId = "tn.monfrancais.intelligent"; minSdk = 24; targetSdk = 36; versionCode = 5; versionName = "1.3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    // Un APK par type de processeur, et un APK universel si l'on ne sait pas lequel prendre. -Px86 ajoute les émulateurs Android TV 32 bits.
    splits { abi { isEnable = true; reset(); include("arm64-v8a", "armeabi-v7a", "x86_64"); if (providers.gradleProperty("x86").isPresent) include("x86"); isUniversalApk = true } }
    signingConfigs { if (keystore != null) create("release") { storeFile = rootProject.file(keystore.getProperty("storeFile")); storePassword = keystore.getProperty("storePassword"); keyAlias = keystore.getProperty("keyAlias"); keyPassword = keystore.getProperty("keyPassword") } }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"); signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug").takeIf { providers.gradleProperty("cleEssai").isPresent } } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    androidResources { noCompress += listOf("onnx", "ogg", "webp") }
    packaging { jniLibs { excludes += listOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so"); useLegacyPackaging = true } }
    sourceSets { listOf("test", "androidTest").forEach { getByName(it).kotlin.srcDir("src/partage/kotlin") } }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.maxHeapSize = "2g"; it.maxParallelForks = 3; providers.gradleProperty("shotSpec").orNull?.let { v -> it.systemProperty("shotSpec", v); it.outputs.upToDateWhen { false } }; it.systemProperty("shots", rootProject.file("build/shots").path); it.systemProperty("robolectric.graphicsMode", "NATIVE"); it.testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } } } }
    lint { abortOnError = true; disable += listOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi"); textReport = true }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    implementation(project(":domain")); implementation(files("libs/sherpa-onnx-2.0.4.aar"))
    implementation(platform(libs.compose.bom)); implementation(libs.compose.ui); implementation(libs.compose.foundation); implementation(libs.compose.material3)
    implementation(libs.activity.compose); implementation(libs.core.ktx); implementation(libs.lifecycle.viewmodel); implementation(libs.lifecycle.runtime); implementation(libs.navigation.compose)
    implementation(libs.room.runtime); implementation(libs.room.ktx); ksp(libs.room.compiler); implementation(libs.datastore); implementation(libs.coroutines.android); implementation(libs.zxing)
    testImplementation(libs.junit); testImplementation(libs.robolectric); testImplementation(libs.androidx.test.ext); testImplementation(libs.coroutines.test)
    testImplementation(platform(libs.compose.bom)); testImplementation(libs.compose.test.junit4); debugImplementation(libs.compose.test.manifest)
    androidTestImplementation(libs.androidx.test.ext); androidTestImplementation(libs.androidx.test.runner); androidTestImplementation(platform(libs.compose.bom)); androidTestImplementation(libs.compose.test.junit4)
}
