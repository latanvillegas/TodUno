plugins { alias(libs.plugins.android.application) }
android {
    namespace = "com.toduno.voiceengine"
    compileSdk { version = release(36) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.toduno.voiceengine"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64") }
    }
    buildTypes { release { isMinifyEnabled = false; signingConfig = null } }
    packaging { resources { merges += setOf("META-INF/LICENSE*", "META-INF/NOTICE*") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
}
dependencies {
    implementation(files("libs/sherpa-onnx-2.0.3.aar"))
    implementation("org.apache.commons:commons-compress:1.28.0")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation("androidx.activity:activity:1.10.1")
    testImplementation(libs.junit)
}
