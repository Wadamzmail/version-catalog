plugins {
  id("com.android.library")
  id("kotlin-android")
}

android {
  namespace = "dev.mutwakil.androidide.versioncatalog"
  compileSdk = 36

  defaultConfig {
    minSdk = 23
  }
  
  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro"
      )
    }
  }
  
   compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
   }

   kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget("17"))
        }
   }
}

dependencies {
  // Core Android dependencies
  api("androidx.annotation:annotation:1.7.0")
  implementation("net.vieiro:toml-java:13.5.1")
  api(libs.slf4j)
  
  testImplementation(kotlin("test"))
}