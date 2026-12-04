import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import org.gradle.api.tasks.Sync
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

/*
 * Robolectric normally downloads its Android SDK directly during test execution.
 * Resolve exact API 24 and API 36 preinstrumented JARs through Gradle's Maven
 * Central repositories/cache instead. Keep each SDK in its own configuration
 * to prevent Gradle's same-module version conflict resolution from dropping
 * the older SDK. Neither configuration enters the APK or runtime classpath.
 */
val releaseRobolectricSdk by configurations.creating {
  isCanBeResolved = true
  isCanBeConsumed = false
  isTransitive = false
}
val releaseRobolectricLegacySdk by configurations.creating {
  isCanBeResolved = true
  isCanBeConsumed = false
  isTransitive = false
}
val releaseRobolectricSdkDirectory = layout.buildDirectory.dir("robolectric-sdk/release")
val prepareReleaseRobolectricSdk by tasks.registering(Sync::class) {
  from(releaseRobolectricSdk, releaseRobolectricLegacySdk)
  into(releaseRobolectricSdkDirectory)
  doLast {
    val directory = releaseRobolectricSdkDirectory.get().asFile
    for (name in listOf(
      "android-all-instrumented-7.0.0_r1-robolectric-r1-i7.jar",
      "android-all-instrumented-16-robolectric-13921718-i7.jar"
    )) {
      val jar = directory.resolve(name)
      check(jar.isFile && jar.length() > 0L) { "Missing offline Robolectric SDK: $name" }
    }
  }
}

// Temporary owner-authorized PR #39 preview; no production signing.
val todunoPreview = System.getenv("TODUNO_CI_PREVIEW") == "true"
if (todunoPreview) {
  check(System.getenv("GITHUB_ACTIONS") == "true" &&
    System.getenv("CI") == "true" &&
    System.getenv("GITHUB_HEAD_REF") == "fix/0.0.4-foundation-integrity" &&
    System.getenv("TODUNO_CI_UNSIGNED_RELEASE") == "true") {
    "Preview mode is restricted to the reviewed PR branch and unsigned CI assembly"
  }
}

android {
  namespace = "com.example"
  compileSdk { version = release(36) { minorApiLevel = 1 } }

  defaultConfig {
    applicationId = "com.aistudio.selenialunar.kxmpzq"
    manifestPlaceholders["todunoAppLabel"] =
      if (todunoPreview) "@string/toduno_preview_app_name" else "@string/app_name"
    minSdk = 24
    targetSdk = 36
    versionCode = 20004
    versionName = "0.0.4"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      if (todunoPreview) applicationIdSuffix = ".preview"
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // The isolated CI build produces an unsigned intermediate only.
      // Existing AI Studio signing remains unchanged outside that explicit mode.
      signingConfig = if (System.getenv("TODUNO_CI_UNSIGNED_RELEASE") == "true") {
        check(System.getenv("GITHUB_ACTIONS") == "true" && System.getenv("CI") == "true") {
          "Unsigned release mode is restricted to GitHub Actions"
        }
        null
      } else {
        signingConfigs.getByName("release")
      }
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions {
    unitTests {
      isIncludeAndroidResources = true
      all {
        if (it.name == "testReleaseUnitTest") {
          it.dependsOn(prepareReleaseRobolectricSdk)
          it.inputs.dir(releaseRobolectricSdkDirectory)
          it.systemProperty("robolectric.dependency.dir", releaseRobolectricSdkDirectory.get().asFile.absolutePath)
          it.systemProperty("robolectric.offline", "true")
          it.systemProperty("robolectric.usePreinstrumentedJars", "true")
        }
        it.testLogging {
          events("passed", "failed", "skipped")
          exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
          showCauses = true
          showStackTraces = true
        }
      }
    }
  }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Room schema export: track the directory as an input to KSP, without adding a plugin.
class RoomSchemaArgProvider(
  @get:InputDirectory
  @get:PathSensitive(PathSensitivity.RELATIVE)
  val schemaDir: File
) : CommandLineArgumentProvider {
  override fun asArguments(): Iterable<String> = listOf("room.schemaLocation=${schemaDir.path}")
}

ksp {
  arg(RoomSchemaArgProvider(file("schemas")))
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  // Official native voice runtime; provision and verify via scripts/provision_voice_runtime.py.
  implementation(files("libs/sherpa-onnx-1.13.8.aar"))
  // Must match Robolectric 4.16.1 and the API 24/36 host test annotations.
  add(releaseRobolectricSdk.name, "org.robolectric:android-all-instrumented:16-robolectric-13921718-i7")
  add(releaseRobolectricLegacySdk.name, "org.robolectric:android-all-instrumented:7.0.0_r1-robolectric-r1-i7")
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  // implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.compose.ui.test.junit4)
  // ReleaseComposeHost registers its activity in Robolectric only; no test manifest in the APK.
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
