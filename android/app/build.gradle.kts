import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Version from the latest git tag: v0.2.1 → "0.2.1", code 2010000; 3 commits
// later → "0.2.1-3-gabc1234", code 2010003.
val gitVersion: Pair<String, Int> = run {
    val desc = runCatching {
        providers.exec { commandLine("git", "describe", "--tags", "--match", "v*") }
            .standardOutput.asText.get().trim().removePrefix("v")
    }.getOrDefault("0.0.0")
    val m = Regex("""^(\d+)\.(\d+)\.(\d+)(?:-(\d+)-g\w+)?""").find(desc)
    val (major, minor, patch, ahead) = m?.destructured ?: return@run desc to 1
    desc to (major.toInt() * 1_000_000 + minor.toInt() * 10_000 + patch.toInt() * 100 + minOf(ahead.ifEmpty { "0" }.toInt(), 99))
}

// Release signing key, from android/keystore.properties (storeFile, storePassword,
// keyAlias, keyPassword) or HURMAT_KEYSTORE* environment variables (CI).
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    System.getenv("HURMAT_KEYSTORE")?.let {
        put("storeFile", it)
        put("storePassword", System.getenv("HURMAT_KEYSTORE_PASSWORD"))
        put("keyAlias", System.getenv("HURMAT_KEY_ALIAS"))
        put("keyPassword", System.getenv("HURMAT_KEY_PASSWORD"))
    }
}

android {
    namespace = "org.hurmat.tasaaweer"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.hurmat.tasaaweer"
        // takeScreenshotOfWindow and attachAccessibilityOverlayToWindow are API 34.
        minSdk = 34
        targetSdk = 36
        versionCode = gitVersion.second
        versionName = gitVersion.first
    }

    signingConfigs {
        if (signing.containsKey("storeFile")) create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("storePassword")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("keyPassword")
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
        }
        // Installs beside the release app, so experiments don't disturb daily use.
        debug {
            applicationIdSuffix = ".debug"  // named "Hurmat (dev)" in src/debug
        }
    }

    ndkVersion = "28.2.13676358"
    defaultConfig.ndk.abiFilters += "arm64-v8a"
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/models"))

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// The model files come from the desktop project's models/ directory
// (tools/export_models.sh), renamed for the assets folder. Only the nano
// models the app uses, unless -Phurmat.allModels (for experiments with
// probe.sh set model=yolo11s-seg).
val modelNames = listOf("yolo11n-seg", "yolo11n-pose") +
    if (project.hasProperty("hurmat.allModels")) listOf("yolo11s-seg", "yolo11s-pose") else emptyList()
val copyModels by tasks.registering(Sync::class) {
    inputs.property("models", modelNames)
    for (name in modelNames) {
        from("../../models/${name}_ncnn_model") {
            include("model.ncnn.param", "model.ncnn.bin")
            rename { it.replace("model.ncnn", name) }
        }
    }
    into(layout.buildDirectory.dir("generated/models"))
}
tasks.named("preBuild") { dependsOn(copyModels) }
