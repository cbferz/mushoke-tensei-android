import java.security.MessageDigest

plugins { id("com.android.application") }

val releaseStore = file("release.keystore")
val credentials = listOf("KEYSTORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").map { System.getenv(it) }
val canSign = releaseStore.exists() && credentials.all { !it.isNullOrBlank() }

// The music is shared between the mobile and HD variants.
val fullPack = providers.gradleProperty("standalone").isPresent
val pack = layout.buildDirectory.dir("generated/valley/" + if (fullPack) "full" else "lite")
val musicDir = layout.buildDirectory.dir("generated/valley/music")
val javaBin = File(System.getProperty("java.home"),"bin/java")
val compiler = File(System.getProperty("java.home"),"bin/javac")
fun runBake(vararg args: String) {
    val p = ProcessBuilder(*args).inheritIO().start()
    check(p.waitFor()==0) { "Unable to bake assets" }
}
val bakeScore by tasks.registering {
    val score = rootProject.file("scripts/Score.java")
    inputs.file(score)
    outputs.dir(musicDir)
    doLast {
        val dst=musicDir.get().asFile
        dst.deleteRecursively()
        runBake(javaBin.absolutePath,"-Xmx360m",score.absolutePath,dst.absolutePath,"--ogg")
    }
}
val bakePack by tasks.registering {
    val flare = rootProject.file("scripts/Flare.java")
    val relief = rootProject.file("scripts/Relief.java")
    val route = file("src/main/java/com/cbferz/mushokutensei/Trail.java")
    inputs.files(flare,relief,route)
    inputs.property("full",fullPack)
    outputs.dir(pack)
    doLast {
        val dst=pack.get().asFile
        dst.deleteRecursively()
        dst.mkdirs()
        runBake(javaBin.absolutePath,"-Xmx360m",flare.absolutePath,dst.absolutePath,if(fullPack) "128" else "64")
        val classes=temporaryDir.absolutePath
        runBake(compiler.absolutePath,"-d",classes,relief.absolutePath,route.absolutePath)
        runBake(javaBin.absolutePath,"-Xmx200m","-cp",classes,"com.cbferz.mushokutensei.Relief",dst.absolutePath,if(fullPack) "4096" else "1024")
    }
}
android {
    sourceSets.getByName("main").assets.srcDir(pack).srcDir(musicDir)
    androidResources { noCompress += listOf("ogg", "flare", "land") }
    namespace = "com.cbferz.mushokutensei"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.cbferz.mushokutensei"
        minSdk = 24
        targetSdk = 35
        versionCode = 22
        versionName = "2.1"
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
            applicationIdSuffix = if (providers.gradleProperty("standalone").isPresent) ".steel.gates" else ".gates.mobile"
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
tasks.named("preBuild") { dependsOn(checkAvatar,bakePack,bakeScore) }

dependencies { testImplementation("junit:junit:4.13.2") }
