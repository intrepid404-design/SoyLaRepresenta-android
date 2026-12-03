import java.util.Properties

plugins { id("com.android.application") } // Kotlin is built in since plugin 9.0

// The website address lives in local.properties (never uploaded to GitHub).
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val appUrl: String = localProps.getProperty("app.url") ?: "https://YOUR-PUBLISHED-SITE.example"

android {
    namespace = "app.soylarepresenta"
    compileSdk = 36
    buildFeatures { resValues = true }
    defaultConfig {
        applicationId = "app.soylarepresenta"
        minSdk = 24; targetSdk = 36
        versionCode = 1; versionName = "1.0"
        resValue("string", "app_url", appUrl)
    }
    buildTypes { release { isMinifyEnabled = false } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
