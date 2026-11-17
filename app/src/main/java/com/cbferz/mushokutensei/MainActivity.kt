package com.cbferz.mushokutensei

import android.os.Bundle
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

class MainActivity : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val configuration = AndroidApplicationConfiguration().apply {
            // Prefer the widest device compatibility over multisampled rendering.
            useImmersiveMode = true
            useWakelock = false
            numSamples = 0
        }
        initialize(MushokuGame(), configuration)
    }
}
