plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.android.kmp.library)
}

kotlin {
  androidLibrary {
    namespace = "com.example.shared"
    compileSdk = 37
    minSdk = 24
  }

  listOf(
    iosArm64(),
    iosSimulatorArm64(),
    iosX64(),
  ).forEach { iosTarget ->
    iosTarget.binaries.framework {
      baseName = "SharedNvc"
      isStatic = true
    }
  }

  sourceSets {
    commonMain.dependencies {
      // Pure Kotlin stdlib only so commonMain compiles cleanly for both Android & iOS
    }
    commonTest.dependencies {
      implementation(kotlin("test"))
    }
  }
}
