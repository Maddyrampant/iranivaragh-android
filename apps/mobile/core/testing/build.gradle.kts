plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "ir.iraniyaragh.core.testing"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig { minSdk = 26 }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(libs.junit4)
    implementation(libs.kotlinx.coroutines.test)
}
