package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music

/**
 * Region-aware original ambient soundscapes generated for Aether Valley.
 * Audio remains optional: missing or unsupported files never block gameplay.
 */
class AudioManager {
    private val tracks = mutableMapOf<String, Music>()
    private var active: Music? = null
    private var activeArea = ""

    fun startAmbient() = setArea("forest")

    fun setArea(area: String) {
        if (area == activeArea) return
        val name = area.takeIf { it in setOf("forest", "village", "ruins", "night") } ?: "forest"
        try {
            val next = tracks.getOrPut(name) {
                val file = Gdx.files.internal("audio/$name.wav")
                if (!file.exists()) return
                Gdx.audio.newMusic(file).apply {
                    isLooping = true
                    volume = 0.18f
                }
            }
            if (active !== next) {
                active?.pause()
                active = next
                activeArea = name
                next.play()
            }
        } catch (error: Exception) {
            Gdx.app.log("AetherValley", "Ambient audio unavailable: $name")
            activeArea = name
        }
    }

    fun setEnabled(enabled: Boolean) {
        if (enabled) active?.play() else active?.pause()
    }

    fun dispose() {
        active?.stop()
        tracks.values.forEach { it.dispose() }
        tracks.clear()
        active = null
        activeArea = ""
    }
}
