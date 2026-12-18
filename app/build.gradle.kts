import java.security.MessageDigest

plugins { id("com.android.application") }

val releaseStore = file("release.keystore")
val credentials = listOf("KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").map { System.getenv(it) }
val canSign = releaseStore.exists() && credentials.all { !it.isNullOrBlank() }

android {
    namespace = "com.cbferz.mushokutensei"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.cbferz.mushokutensei"
        minSdk = 24
        targetSdk = 35
        versionCode = 19
        versionName = "1.9.0"
    }
    signingConfigs {
        if (canSign) create("release") {
            storeFile = releaseStore
            storePassword = credentials[0]
            keyAlias = credentials[1]
            keyPassword = credentials[2]
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = if (providers.gradleProperty("standalone").isPresent) ".steel.crowns" else ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            if (canSign) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Hero reads a compact, known interleaved layout. A replacement needs new offsets and pivots.
val checkAvatar by tasks.registering {
    val avatar = file("src/main/assets/characters/rudeus.glb")
    inputs.file(avatar)
    doLast {
        val hash = MessageDigest.getInstance("SHA-256").digest(avatar.readBytes())
            .joinToString("") { "%02x".format(it) }
        check(hash == "68553230e9de2a46254aa2149ec8b58b232f52ce8cd1be03ee87497c396793d2") {
            "Update Hero.java for the new avatar layout before packaging."
        }
    }
}
tasks.named("preBuild") { dependsOn(checkAvatar) }

dependencies { testImplementation("junit:junit:4.13.2") }
