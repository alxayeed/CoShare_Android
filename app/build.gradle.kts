import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
  alias(libs.plugins.google.services)
}

val localProps = Properties().apply {
  val file = rootProject.file("local.properties")
  if (file.exists()) {
    file.inputStream().use { load(it) }
  }
}

fun prop(key: String, default: String = ""): String =
  localProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: default

val localApiBaseUrl = prop("COSHARE_LOCAL_API_BASE_URL", "http://10.0.2.2:54421/functions/v1/api")
val localRealtimeUrl = prop("COSHARE_LOCAL_REALTIME_URL", "ws://10.0.2.2:54421/realtime/v1")
val localSupabaseAnonKey = prop(
  "COSHARE_LOCAL_SUPABASE_ANON_KEY",
  "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZS1kZW1vIiwicm9sZSI6ImFub24iLCJleHAiOjE5ODM4MTI5OTZ9.CRXP1A7WOeoJeXxjNni43kdQwgnWNReilDMblYTn_I0"
)

val remoteApiBaseUrl = prop(
  "COSHARE_REMOTE_API_BASE_URL",
  prop("COSHARE_API_BASE_URL", "https://zwsphynnizostjffgmio.supabase.co/functions/v1/api")
)
val remoteRealtimeUrl = prop(
  "COSHARE_REMOTE_REALTIME_URL",
  "wss://zwsphynnizostjffgmio.supabase.co/realtime/v1"
)
val remoteSupabaseAnonKey = prop("COSHARE_REMOTE_SUPABASE_ANON_KEY")

// OneSignal app id (public). Empty means push is switched off and the SDK is not started.
val oneSignalAppId = prop("COSHARE_ONESIGNAL_APP_ID")
val uploadStoreFile = prop("COSHARE_UPLOAD_STORE_FILE")

val googleWebClientId = prop(
  "GOOGLE_WEB_CLIENT_ID",
  "1005384570958-od60uv4ip35ned6k2ddi71pjndofu2l0.apps.googleusercontent.com"
)

android {
  namespace = "com.raindropstudio.coshare"
  compileSdk = 37

  defaultConfig {
    applicationId = "com.raindropstudio.coshare"
    minSdk = 24
    targetSdk = 37
    versionCode = 16
    versionName = "0.2.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    buildConfigField("String", "ONESIGNAL_APP_ID", "\"$oneSignalAppId\"")
  }

  signingConfigs {
    // Upload key for Play. Credentials come from local.properties (never committed);
    // without them the release build stays unsigned.
    if (uploadStoreFile.isNotEmpty()) {
      create("upload") {
        storeFile = rootProject.file(uploadStoreFile)
        storePassword = prop("COSHARE_UPLOAD_STORE_PASSWORD")
        keyAlias = prop("COSHARE_UPLOAD_KEY_ALIAS")
        keyPassword = prop("COSHARE_UPLOAD_KEY_PASSWORD")
      }
    }
  }

  flavorDimensions += "environment"
  productFlavors {
    create("dev") {
      dimension = "environment"
      isDefault = true
      versionNameSuffix = "-dev"
      buildConfigField("String", "FLAVOR_ENV", "\"dev\"")
      buildConfigField("String", "COSHARE_TARGET", "\"local\"")
      buildConfigField("String", "API_BASE_URL", "\"$localApiBaseUrl\"")
      buildConfigField("String", "REALTIME_URL", "\"$localRealtimeUrl\"")
      buildConfigField("String", "SUPABASE_ANON_KEY", "\"$localSupabaseAnonKey\"")
    }
    create("uat") {
      dimension = "environment"
      buildConfigField("String", "FLAVOR_ENV", "\"uat\"")
      buildConfigField("String", "COSHARE_TARGET", "\"remote\"")
      buildConfigField("String", "API_BASE_URL", "\"$remoteApiBaseUrl\"")
      buildConfigField("String", "REALTIME_URL", "\"$remoteRealtimeUrl\"")
      buildConfigField("String", "SUPABASE_ANON_KEY", "\"$remoteSupabaseAnonKey\"")
    }
  }

  buildTypes {
    release {
      if (uploadStoreFile.isNotEmpty()) {
        signingConfig = signingConfigs.getByName("upload")
      }
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    isCoreLibraryDesugaringEnabled = true
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
  arg("room.incremental", "true")
  arg("room.generateKotlin", "true")
}

dependencies {
  coreLibraryDesugaring(libs.desugar.jdk.libs)
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.core.splashscreen)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose & Adaptive
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.material3.window.size)
  implementation(libs.androidx.compose.material.icons.extended)
  debugImplementation(libs.androidx.compose.ui.tooling)
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Navigation 3
  implementation(libs.androidx.navigation3.ui)
  implementation(libs.androidx.navigation3.runtime)
  implementation(libs.androidx.lifecycle.viewmodel.navigation3)

  // Hilt + WorkManager DI
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)
  implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
  implementation(libs.androidx.hilt.work)
  ksp(libs.androidx.hilt.compiler)

  // Room + WorkManager
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.work.runtime.ktx)

  // Preferences & Security
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.tink.android)
  implementation(libs.androidx.biometric)

  // Ktor Client & Serialization
  implementation(libs.ktor.client.okhttp)
  implementation(libs.ktor.client.content.negotiation)
  implementation(libs.ktor.serialization.kotlinx.json)
  implementation(libs.ktor.client.websockets)
  implementation(libs.ktor.client.logging)
  implementation(libs.kotlinx.serialization.json)

  // Auth (Credential Manager + Google ID)
  implementation(libs.androidx.credentials.core)
  implementation(libs.androidx.credentials.play.services.auth)
  implementation(libs.googleid)

  // Media (CameraX + Coil 3)
  implementation(libs.androidx.camera.core)
  implementation(libs.androidx.camera.camera2)
  implementation(libs.androidx.camera.lifecycle)
  implementation(libs.androidx.camera.view)
  implementation(libs.coil.compose)
  implementation(libs.coil.network.okhttp)
  implementation(libs.androidx.exifinterface)

  // Push Notifications (FCM)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.messaging)
  implementation(libs.androidx.browser)
  implementation(libs.onesignal.core)
  implementation(libs.onesignal.notifications)

  // Unit & Instrumented Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.ktor.client.mock)
  testImplementation(libs.androidx.room.testing)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
  androidTestImplementation(libs.androidx.work.testing)
  androidTestImplementation(libs.hilt.android.testing)
}
