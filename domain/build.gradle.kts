plugins { alias(libs.plugins.kotlin.jvm); alias(libs.plugins.kotlin.serialization) }
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
java { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
dependencies { api(libs.serialization.json); testImplementation(libs.junit); testImplementation(kotlin("test-junit")); testImplementation(libs.onnxruntime.jvm) }
tasks.test { useJUnit(); systemProperty("assets", rootProject.file("app/src/main/assets").path); systemProperty("tools", rootProject.file("tools").path); testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT } }
