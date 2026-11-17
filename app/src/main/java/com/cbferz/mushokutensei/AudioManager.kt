package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.audio.Music

/**
 * Optional audio loader. The game remains fully playable when no audio assets
 * are bundled; add licensed OGG files under assets/audio to enable ambience.
 */
class AudioManager {
    private var ambient: Music? = null

    fun startAmbient() {
        if (ambient != null) return
        val file = Gdx.files.internal("audio/ambient.ogg")
        if (!file.exists()) return
        ambient = Gdx.audio.newMusic(file).apply {
            isLooping = true
            volume = 0.22f
            play()
        }
    }

    fun setEnabled(enabled: Boolean) {
        if (enabled) ambient?.play() else ambient?.pause()
    }

    fun dispose() {
        ambient?.stop()
        ambient?.dispose()
        ambient = null
    }
}
