// Builds the Sniply Android app:  gradlew assembleRelease  (from this folder)
// The app carries its own Python, yt-dlp, ffmpeg and QuickJS (from youtubedl-android) and runs
// the same app.py as the computer version, so nothing else has to be installed on the phone.
plugins {
    id("com.android.application") version "9.5.3"
}

android {
    namespace = "io.github.arin117kaushik.ytclip"
    compileSdk = 34
    defaultConfig {
        applicationId = "io.github.arin117kaushik.ytclip"
        minSdk = 24
        targetSdk = 34
        versionCode = 7
        versionName = "2.2.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    signingConfigs {
        // The standard debug key, so this installs over earlier builds without uninstalling.
        getByName("debug")
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    sourceSets["main"].apply {
        manifest.srcFile("AndroidManifest.xml")
        java.srcDirs("src")
        res.srcDirs("res")
        assets.srcDirs("build/sniply")
    }
    packaging { jniLibs.useLegacyPackaging = true }  // the bundled programs must be real files to run
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("io.github.junkfood02.youtubedl-android:library:0.18.1")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.18.1")
}

// The Python side of the app: the same files the computer version runs.
val copyPython by tasks.registering(Copy::class) {
    from("..") { include("app.py", "clip.py", "insta.py", "web/**") }
    from("sniply_android.py")
    into(layout.buildDirectory.dir("sniply/sniply"))
}
tasks.named("preBuild") { dependsOn(copyPython) }
