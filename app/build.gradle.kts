import java.awt.image.BufferedImage
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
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
val gdxNatives by configurations.creating

// Extract classifier-JAR native libraries into Android jniLibs/<abi>/ before packaging.
val extractGdxNatives by tasks.registering {
    inputs.files(gdxNatives)
    outputs.dir(generatedJniLibs)
    doLast {
        val output = generatedJniLibs.get().asFile
        output.deleteRecursively()
        // Exact match on the classifier suffix. A plain contains("natives-x86") also matches
        // "natives-x86_64", which put the 64-bit library into lib/x86/ and left x86_64 empty.
        val classifierPattern = Regex("""-natives-(armeabi-v7a|arm64-v8a|x86_64|x86)\.jar$""")
        val archives = gdxNatives.files
        check(archives.isNotEmpty()) { "No libGDX native classifier archives resolved." }
        archives.forEach { archive ->
            val abi = classifierPattern.find(archive.name)?.groupValues?.get(1)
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
        listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64").forEach { abi ->
            check(packaged.any { it.parentFile.name == abi }) {
                "$abi libGDX native library was not extracted."
            }
        }
        check(packaged.size == 4) { "Expected 4 libgdx.so (one per ABI), got ${packaged.size}." }
        logger.lifecycle("Extracted ${packaged.size} libGDX native libraries into jniLibs.")
    }
}

val generateAetherAssets by tasks.registering {
    outputs.dir(generatedAetherAssets)
    doLast {
        val root = generatedAetherAssets.get().asFile
        val textureDir = File(root, "textures").apply { mkdirs() }
        val audioDir = File(root, "audio").apply { mkdirs() }
        val size = 1024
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
                    val broad = sin(2.0 * PI * (u * (3 + index % 3) + v * (2 + index % 4)))
                    val fine = cos(2.0 * PI * (u * 37.0 - v * 29.0 + index))
                    val grain = sin(2.0 * PI * (u * 113.0 + v * 97.0 + index * 0.17))
                    val hash = sin((x * 127.1 + y * 311.7 + index * 74.7)) * 43758.5453
                    val noise = (hash - floor(hash)) * 2.0 - 1.0
                    val n = (broad * 0.19 + fine * 0.12 + grain * 0.07 + noise * 0.24)
                    val r = (base[0] + base[3] + (base[3] - base[0]) * n).toInt().coerceIn(0, 255)
                    val g = (base[1] + base[4] + (base[4] - base[1]) * n).toInt().coerceIn(0, 255)
                    val b = (base[2] + base[5] + (base[5] - base[2]) * n).toInt().coerceIn(0, 255)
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
    sourceSets.getByName("main").jniLibs.srcDir(generatedJniLibs)
    namespace = "com.cbferz.mushokutensei"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.cbferz.mushokutensei"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "0.3.1"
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
            isMinifyEnabled = false
            isShrinkResources = false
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

tasks.named("preBuild").configure { dependsOn(generateAetherAssets, extractGdxNatives) }
tasks.configureEach {
    if (name == "mergeDebugAssets" || name == "mergeReleaseAssets") dependsOn(generateAetherAssets)
}

dependencies {
    implementation("com.badlogicgames.gdx:gdx:$gdxVersion")
    implementation("com.badlogicgames.gdx:gdx-backend-android:$gdxVersion")
    implementation("com.github.mgsx-dev.gdx-gltf:gltf:2.3.0")
    testImplementation("junit:junit:4.13.2")

    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-armeabi-v7a")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-arm64-v8a")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86")
    gdxNatives("com.badlogicgames.gdx:gdx-platform:$gdxVersion:natives-x86_64")
}

// Show the real assertion message in CI logs instead of just "AssertionError at line N".
tasks.withType<Test>().configureEach {
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
