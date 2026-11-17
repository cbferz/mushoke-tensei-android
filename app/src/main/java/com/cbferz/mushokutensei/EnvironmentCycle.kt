package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import kotlin.math.PI
import kotlin.math.sin

class EnvironmentCycle(private val environment: Environment) {
    private val sun = DirectionalLight()
    private var elapsed = 0f
    private var weatherElapsed = 0f
    private var weatherIndex = 0
    private val weatherNames = arrayOf("CLEAR", "MIST", "BREEZE")

    init {
        environment.add(sun)
        applyLighting(0.35f)
    }

    fun update(delta: Float): String {
        elapsed = (elapsed + delta) % 240f
        weatherElapsed += delta
        if (weatherElapsed >= 85f) {
            weatherElapsed = 0f
            weatherIndex = (weatherIndex + 1) % weatherNames.size
        }
        val daylight = (0.5f + 0.5f * sin((elapsed / 240f * 2f * PI - PI / 2f))).toFloat()
        applyLighting(daylight)
        return weatherNames[weatherIndex]
    }

    private fun applyLighting(daylight: Float) {
        val strength = 0.18f + daylight * 0.72f
        val ambient = Color(0.16f + daylight * 0.52f, 0.19f + daylight * 0.53f, 0.28f + daylight * 0.48f, 1f)
        if (weatherIndex == 1) ambient.mul(0.76f, 0.79f, 0.84f, 1f)
        environment.set(ColorAttribute(ColorAttribute.AmbientLight, ambient))
        val sunColor = if (daylight < 0.22f) Color(0.28f, 0.34f, 0.52f, 1f)
            else Color(1f, 0.88f, 0.68f, 1f)
        sun.set(sunColor.r * strength, sunColor.g * strength, sunColor.b * strength, -0.65f, -0.8f, -0.25f)
    }

    fun skyColor(): Color {
        val daylight = (0.5f + 0.5f * sin((elapsed / 240f * 2f * PI - PI / 2f))).toFloat()
        val color = Color(0.035f + daylight * 0.43f, 0.055f + daylight * 0.56f, 0.12f + daylight * 0.68f, 1f)
        if (weatherIndex == 1) color.mul(0.72f, 0.78f, 0.86f, 1f)
        return color
    }

    fun weatherLabel(): String = weatherNames[weatherIndex]
}
