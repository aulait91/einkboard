plugins { id("com.android.application") }

// Some Windows test workers cannot load classes from a non-ASCII build path.
providers.gradleProperty("imeBuildDir").orNull?.let { layout.buildDirectory.set(file(it)) }

android {
    namespace = "dev.poke2.ime"
    compileSdk = 37
    defaultConfig {
        applicationId = "dev.poke2.ime"
        minSdk = 28
        targetSdk = 35
        versionCode = 2
        versionName = "1.0.0"
    }
}

dependencies { testImplementation("junit:junit:4.13.2") }
