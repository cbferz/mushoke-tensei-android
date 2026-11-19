package com.cbferz.mushokutensei

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Plain Android screen (no libGDX, no OpenGL) that shows the real error instead of a silent
 * close. Runs in its own process (":crash") so it survives the crash of the game process.
 */
class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val report = intent?.getStringExtra(CrashLog.EXTRA_TRACE)
            ?: CrashLog.readCrashFile(this)
            ?: "No crash report was found."

        val pad = (12 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            setBackgroundColor(0xFF10161F.toInt())
        }
        root.addView(TextView(this).apply {
            text = "Aether Valley stopped because of an error"
            textSize = 18f
            setTextColor(0xFFFFD27A.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Press Copy or Share and send this text to the developer. It contains the exact cause."
            textSize = 13f
            setTextColor(0xFFB8C4D0.toInt())
            setPadding(0, pad / 2, 0, pad / 2)
        })
        val scroll = ScrollView(this)
        scroll.addView(TextView(this).apply {
            text = report
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextColor(0xFFE6EDF3.toInt())
            setTextIsSelectable(true)
        })
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }.also {
            buttons.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        button("Copy") {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("Aether Valley crash", report))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
        button("Share") {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, "Aether Valley crash report")
                .putExtra(Intent.EXTRA_TEXT, report)
            startActivity(Intent.createChooser(send, "Share crash report"))
        }
        button("Restart") {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            finish()
        }
        button("Close") { finish() }
        root.addView(buttons)
        setContentView(root)
    }
}
