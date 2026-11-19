package com.cbferz.mushokutensei

import android.app.AlertDialog
import android.os.Bundle
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

class MainActivity : AndroidApplication() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // First thing: nothing below may fail silently.
        CrashLog.install(applicationContext)
        CrashLog.stage("MainActivity.onCreate")
        super.onCreate(savedInstanceState)
        try {
            val configuration = AndroidApplicationConfiguration().apply {
                // Prefer the widest device compatibility over multisampled rendering.
                useImmersiveMode = true
                useWakelock = false
                numSamples = 0
            }
            CrashLog.stage("libGDX initialize() starting")
            initialize(MushokuGame(), configuration)
            CrashLog.stage("libGDX initialize() returned")
        } catch (error: Throwable) {
            // UnsatisfiedLinkError, NoClassDefFoundError, ExceptionInInitializerError,
            // "OpenGL ES 2.0 required" and similar all end up here.
            CrashLog.fatal("libGDX initialize() failed", error)
            return
        }
        CrashLog.previousLaunchIncomplete?.let { lastStages ->
            runOnUiThread {
                AlertDialog.Builder(this)
                    .setTitle("Previous launch ended unexpectedly")
                    .setMessage(
                        "The last launch did not finish starting and left no Java error " +
                            "(typically a native crash). Last recorded stages:\n\n$lastStages"
                    )
                    .setPositiveButton("OK", null)
                    .show()
            }
        }
    }
}
