import java.net.URI

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val productionApiBaseUrl = "https://iraniyaragh.com/api/v1/"
val apiBaseUrl: String = (providers.gradleProperty("apiBaseUrl").orNull
    ?: productionApiBaseUrl).trim().let {
    if (!it.endsWith("/")) "$it/" else it
}

val allowedApiHosts = setOf("iraniyaragh.com", "www.iraniyaragh.com")
val allowedLocalApiHosts = setOf("localhost", "127.0.0.1", "10.0.2.2")

fun releaseSecret(name: String): String? = providers.gradleProperty(name).orNull ?: System.getenv(name)

val releaseKeystoreFile = releaseSecret("releaseKeystoreFile")?.let { rootProject.file(it) }
val releaseRepositoryRoot = rootProject.projectDir.parentFile.parentFile.toPath().toAbsolutePath().normalize()
if (releaseKeystoreFile != null) {
    val keystorePath = releaseKeystoreFile.toPath().toAbsolutePath().normalize()
    check(!keystorePath.startsWith(releaseRepositoryRoot)) {
        "releaseKeystoreFile must be outside the repository"
    }
}
val hasReleaseSigning = releaseKeystoreFile?.isFile == true &&
    listOf("releaseKeyAlias", "releaseKeyPassword", "releaseStorePassword")
        .all { releaseSecret(it) != null }

android {
    namespace = "ir.iraniyaragh.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseSecret("releaseStorePassword")
                keyAlias = releaseSecret("releaseKeyAlias")
                keyPassword = releaseSecret("releaseKeyPassword")
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    defaultConfig {
        applicationId = "ir.iraniyaragh.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "API_BASE_URL", "\"$productionApiBaseUrl\"")
        buildConfigField("boolean", "NATIVE_CUSTOMER_AUTH", "false")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.register("verifyApiBaseUrl") {
    doLast {
        val uri = URI(apiBaseUrl)
        val host = uri.host?.lowercase()
        val isLocal = host in allowedLocalApiHosts
        check(uri.scheme == "https" || isLocal && uri.scheme == "http") { "API base URL must use https (http allowed only for local dev hosts)" }
        check(host in allowedApiHosts || isLocal) { "API host is not allowlisted: $host" }
        check(uri.userInfo == null) { "API base URL must not contain credentials" }
        if (!isLocal) check(uri.port == -1) { "Production API base URL must use the default TLS port" }
        check(uri.path.trimEnd('/') == "/api/v1") { "API base URL path must be /api/v1" }
        check(uri.query == null && uri.fragment == null) { "API base URL must not contain query or fragment" }
    }
}

tasks.register("verifyReleaseSecurity") {
    val manifest = file("src/main/AndroidManifest.xml")
    val networkConfig = file("src/main/res/xml/network_security_config.xml")
    val paymentReturn = file("src/main/kotlin/ir/iraniyaragh/app/PaymentReturnLink.kt")
    val legalLinks = file("src/main/kotlin/ir/iraniyaragh/app/LegalLinks.kt")
    inputs.files(manifest, networkConfig, paymentReturn, legalLinks)
    doLast {
        val manifestText = manifest.readText()
        val networkText = networkConfig.readText()
        val returnText = paymentReturn.readText()
        val legalText = legalLinks.readText()
        check("android:allowBackup=\"false\"" in manifestText) { "backup must be disabled" }
        check("android:networkSecurityConfig=\"@xml/network_security_config\"" in manifestText) {
            "network security config must be attached"
        }
        check("android:autoVerify=\"true\"" in manifestText) { "App Link autoVerify is required" }
        allowedApiHosts.forEach { host ->
            check("android:host=\"$host\"" in manifestText) { "missing App Link host: $host" }
        }
        check("android:scheme=\"https\"" in manifestText) { "App Links must be https only" }
        check("android:pathPrefix=\"/payment/\"" in manifestText) { "payment path prefix is required" }
        check("android.permission.READ_SMS" !in manifestText) { "SMS read permission is forbidden" }
        check("android.permission.SEND_SMS" !in manifestText) { "SMS send permission is forbidden" }
        check("cleartextTrafficPermitted=\"false\"" in networkText) { "cleartext must be disabled" }
        check("src=\"user\"" !in networkText) { "user trust anchors are forbidden" }
        check("http://" !in returnText) { "payment return links must be https" }
        check("https://iraniyaragh.com/policies/privacy" in legalText) { "privacy link must be verified" }
        check("https://iraniyaragh.com/policies/terms" in legalText) { "terms link must be verified" }
        check("https://iraniyaragh.com/contact" in legalText) { "disclosure link must be verified" }
    }
}

tasks.register<Zip>("archiveReleaseMapping") {
    dependsOn("assembleRelease")
    from(layout.buildDirectory.dir("outputs/mapping/release"))
    archiveFileName.set("mapping-release.zip")
    destinationDirectory.set(layout.buildDirectory.dir("outputs/mapping/archive"))
}

tasks.matching { it.name == "preBuild" }.configureEach {
    dependsOn("verifyApiBaseUrl", "verifyReleaseSecurity")
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:network"))
    implementation(project(":core:database"))
    implementation(project(":core:datastore"))
    implementation(project(":core:security"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":feature:home"))
    implementation(project(":feature:shop"))
    implementation(project(":feature:catalog"))
    implementation(project(":feature:search"))
    implementation(project(":feature:product"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:wishlist"))
    implementation(project(":feature:cart"))
    implementation(project(":feature:checkout"))
    implementation(project(":feature:orders"))
    implementation(project(":feature:account"))
    implementation(project(":feature:content"))
    implementation(project(":feature:doors"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.serialization.core)
    ksp(libs.hilt.android.compiler)
    ksp(libs.androidx.hilt.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(platform(libs.androidx.compose.bom))
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
