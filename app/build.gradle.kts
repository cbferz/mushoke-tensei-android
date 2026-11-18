import java.awt.image.BufferedImage
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.net.URL
import java.net.HttpURLConnection
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val gdxVersion = "1.13.1"
val releaseStorePassword = System.getenv("KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("KEY_ALIAS")
val releaseKeyPassword = System.getenv("KEY_PASSWORD")
val releaseStoreFile = file("release.keystore")
val hasReleaseSigning = !releaseStorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank() &&
    releaseStoreFile.exists()


val generatedAetherAssets = layout.buildDirectory.dir("generated/aetherAssets")
val generatedJniLibs = layout.buildDirectory.dir("generated/aetherJniLibs")
val generatedWorldModels = layout.buildDirectory.dir("generated/worldModels")
val gdxNatives by configurations.creating

// Extract classifier-JAR native libraries into Android jniLibs/<abi>/ before packaging.
val extractGdxNatives by tasks.registering {
    inputs.files(gdxNatives)
    outputs.dir(generatedJniLibs)
    doLast {
        val output = generatedJniLibs.get().asFile
        output.deleteRecursively()
        val abiByClassifier = mapOf(
            "natives-armeabi-v7a" to "armeabi-v7a",
            "natives-arm64-v8a" to "arm64-v8a",
            "natives-x86" to "x86",
            "natives-x86_64" to "x86_64"
        )
        val archives = gdxNatives.files
        check(archives.isNotEmpty()) { "No libGDX native classifier archives resolved." }
        archives.forEach { archive ->
            val abi = abiByClassifier.entries.firstOrNull { archive.name.contains(it.key) }?.value
                ?: error("Unknown libGDX native archive: ${archive.name}")
            val nativeEntries = zipTree(archive).matching { include("**/*.so") }.files
            check(nativeEntries.isNotEmpty()) { "No .so files found in ${archive.name}" }
            nativeEntries.forEach { nativeFile ->
                val target = File(output, "$abi/${nativeFile.name}")
                target.parentFile.mkdirs()
                nativeFile.copyTo(target, overwrite = true)
            }
        }
        val packaged = output.walkTopDown().filter { it.isFile && it.extension == "so" }.toList()
        check(packaged.any { it.parentFile.name == "arm64-v8a" }) {
            "arm64-v8a libGDX native library was not extracted."
        }
        logger.lifecycle("Extracted ${packaged.size} libGDX native libraries into jniLibs.")
    }
}

// CC0 Kenney GLB assets: downloaded reproducibly at build time and bundled offline.
val downloadWorldModels by tasks.registering {
    outputs.dir(generatedWorldModels)
    doLast {
        val root = generatedWorldModels.get().asFile
        val modelDir = File(root, "models").apply { mkdirs() }
        val files = mapOf(
            "tree-oak.glb" to "packs/nature-kit/tree-oak.glb",
            "tree-detailed.glb" to "packs/nature-kit/tree-detailed.glb",
            "tree-pine.glb" to "packs/nature-kit/tree-pinetallb-detailed.glb",
            "tree-fall.glb" to "packs/nature-kit/tree-default-fall.glb",
            "bush.glb" to "packs/nature-kit/plant-bushdetailed.glb",
            "bush-large.glb" to "packs/nature-kit/plant-bushlarge.glb",
            "grass-large.glb" to "packs/nature-kit/grass-large.glb",
            "rock-a.glb" to "packs/nature-kit/rock-largea.glb",
            "rock-b.glb" to "packs/nature-kit/rock-largec.glb",
            "rock-c.glb" to "packs/nature-kit/rock-largee.glb",
            "mushrooms.glb" to "packs/nature-kit/mushroom-redgroup.glb",
            "flower-purple.glb" to "packs/nature-kit/flower-purpleb.glb",
            "flower-yellow.glb" to "packs/nature-kit/flower-yellowb.glb",
            "campfire.glb" to "packs/nature-kit/campfire-stones.glb",
            "wood-stack.glb" to "packs/nature-kit/log-stacklarge.glb",
            "pine-dead.glb" to "packs/graveyard-kit/pine-crooked.glb",
            "crypt.glb" to "packs/graveyard-kit/crypt-large.glb",
            "lantern.glb" to "packs/graveyard-kit/lantern-glass.glb",
            "castle-tower.glb" to "packs/castle-kit/tower-square.glb",
            "castle-gate.glb" to "packs/castle-kit/gate.glb",
            "npc-male-a.glb" to "packs/mini-characters/character-male-a.glb",
            "npc-male-b.glb" to "packs/mini-characters/character-male-c.glb",
            "npc-female-a.glb" to "packs/mini-characters/character-female-b.glb",
            "npc-female-b.glb" to "packs/mini-characters/character-female-e.glb",
            "enemy-skeleton.glb" to "packs/graveyard-kit/character-skeleton.glb",
            "enemy-ghost.glb" to "packs/graveyard-kit/character-ghost.glb"
        )
        val base = "https://raw.githubusercontent.com/Hidencod/tge-assets/main/"
        files.forEach { (name, relative) ->
            val target = File(modelDir, name)
            if (!target.exists() || target.length() == 0L) {
                val connection = (URL(base + relative).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 45000
                }
                connection.inputStream.use { input: java.io.InputStream ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
            check(target.length() > 20) { "Downloaded GLB asset is empty: $name" }
        }
        File(root, "ASSET-LICENSE.txt").writeText(
            "Environment and character GLB models by Kenney, sourced from Hidencod/tge-assets.\\n" +
            "Licensed CC0 1.0 Universal (public domain dedication).\\n" +
            "https://creativecommons.org/publicdomain/zero/1.0/\\n" +
            "Original pack catalogue: https://kenney.nl/assets\\n"
        )
        logger.lifecycle("Bundled ${files.size} offline CC0 GLB assets (${modelDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }} bytes).")
    }
}

val generateAetherAssets by tasks.registering {
    outputs.dir(generatedAetherAssets)
    doLast {
        val root = generatedAetherAssets.get().asFile
        val textureDir = File(root, "textures").apply { mkdirs() }
        val audioDir = File(root, "audio").apply { mkdirs() }
        val size = 2048
        val palettes = mapOf(
            "grass" to intArrayOf(36, 83, 42, 74, 119, 54),
            "bark" to intArrayOf(65, 39, 24, 119, 78, 42),
            "leaves" to intArrayOf(22, 67, 31, 63, 126, 52),
            "stone" to intArrayOf(66, 72, 82, 145, 151, 160),
            "dirt" to intArrayOf(76, 48, 29, 139, 97, 58),
            "sand" to intArrayOf(126, 103, 67, 193, 166, 111),
            "crystal" to intArrayOf(22, 89, 116, 85, 206, 232),
            "roof" to intArrayOf(58, 31, 35, 132, 66, 59)
        )
        palettes.entries.forEachIndexed { index, entry ->
            val image = BufferedImage(size, size, BufferedImage.TYPE_INT_RGB)
            val base = entry.value
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val u = x.toDouble() / size
                    val v = y.toDouble() / size
                    fun hash2(px: Int, py: Int, salt: Int): Double {
                        val h = sin(px * 127.1 + py * 311.7 + salt * 74.7) * 43758.5453123
                        return (h - floor(h)) * 2.0 - 1.0
                    }
                    val broad = sin(2.0 * PI * (u * (2 + index % 4) + v * (3 + index % 3)))
                    val medium = hash2(x / 17, y / 17, index) * 0.55 +
                        hash2(x / 7, y / 7, index + 11) * 0.30
                    val fine = hash2(x, y, index + 29) * 0.22
                    val grain = when (entry.key) {
                        "grass", "leaves" -> sin(x * 0.075 + sin(y * 0.018) * 2.2) * 0.22
                        "bark" -> sin(x * 0.035 + hash2(x / 9, y / 23, index) * 3.0) * 0.30
                        "stone" -> (1.0 - abs(sin(x * 0.012) * cos(y * 0.014))) * 0.22
                        "dirt", "sand" -> sin((x + y * 0.18) * 0.025) * 0.16
                        "crystal" -> abs(sin((x * 0.7 + y * 0.3) * 0.018)) * 0.32
                        else -> sin(x * 0.028) * cos(y * 0.028) * 0.18
                    }
                    val n = (broad * 0.10 + medium * 0.48 + fine * 0.25 + grain)
                    val r = (base[0] + (base[3] - base[0]) * (0.48 + n)).toInt().coerceIn(0, 255)
                    val g = (base[1] + (base[4] - base[1]) * (0.48 + n)).toInt().coerceIn(0, 255)
                    val b = (base[2] + (base[5] - base[2]) * (0.48 + n)).toInt().coerceIn(0, 255)
                    image.setRGB(x, y, (r shl 16) or (g shl 8) or b)
                }
            }
            ImageIO.write(image, "png", File(textureDir, "${entry.key}.png"))
        }

        // Original, synthesized environmental soundscapes; no third-party recordings.
        val sampleRate = 22050
        val seconds = 24
        val tracks = listOf("forest", "village", "ruins", "night")
        tracks.forEachIndexed { track, name ->
            val file = File(audioDir, "${name}.wav")
            DataOutputStream(BufferedOutputStream(file.outputStream())).use { out ->
                val samples = sampleRate * seconds
                fun le16(value: Int) { out.writeByte(value and 255); out.writeByte((value shr 8) and 255) }
                fun le32(value: Int) {
                    out.writeByte(value and 255); out.writeByte((value shr 8) and 255)
                    out.writeByte((value shr 16) and 255); out.writeByte((value shr 24) and 255)
                }
                out.writeBytes("RIFF"); le32(36 + samples * 2); out.writeBytes("WAVE")
                out.writeBytes("fmt "); le32(16); le16(1); le16(1)
                le32(sampleRate); le32(sampleRate * 2); le16(2); le16(16)
                out.writeBytes("data"); le32(samples * 2)
                var low = 0.0
                for (i in 0 until samples) {
                    val t = i.toDouble() / sampleRate
                    val fade = minOf(1.0, t / 1.5, (seconds - t) / 1.5)
                    val breeze = sin(2.0 * PI * (0.13 + track * 0.025) * t) * 0.035
                    val ripple = sin(2.0 * PI * (0.7 + track * 0.11) * t) * 0.018
                    val hash = sin(i * 12.9898 + track * 78.233) * 43758.5453
                    val white = (hash - floor(hash)) * 2.0 - 1.0
                    low = low * 0.965 + white * 0.035
                    val texture = when (track) {
                        0 -> low * 0.17 + breeze + ripple + sin(2.0 * PI * 0.035 * t) * 0.025
                        1 -> low * 0.12 + breeze * 0.6 + sin(2.0 * PI * 0.22 * t) * 0.018
                        2 -> low * 0.20 + breeze * 0.8 + sin(2.0 * PI * 0.09 * t) * 0.025
                        else -> low * 0.13 + sin(2.0 * PI * 0.045 * t) * 0.022 + ripple * 0.4
                    }
                    val value = (texture * fade * 32767.0).toInt().coerceIn(-32768, 32767)
                    le16(value)
                }
            }
        }
    }
}

android {
    sourceSets.getByName("main").assets.srcDir(generatedAetherAssets)
    sourceSets.getByName("main").assets.srcDir(generatedWorldModels)
    sourceSets.getByName("main").jniLibs.srcDir(generatedJniLibs)
    namespace = "com.cbferz.mushokutensei"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cbferz.mushokutensei"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        create("release") {
            if (hasReleaseSigning) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/DEPENDENCIES"
            )
        }
    }
}

tasks.named("preBuild").configure { dependsOn(generateAetherAssets, extractGdxNatives, downloadWorldModels) }
tasks.configureEach {
    if (name == "mergeDebugAssets" || name == "mergeReleaseAssets") dependsOn(generateAetherAssets, downloadWorldModels)
}

dependencies {
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")
    implementation("com.github.mgsx-dev.gdx-gltf:gltf:2.3.0")

    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-armeabi-v7a")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-arm64-v8a")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86_64")
}
