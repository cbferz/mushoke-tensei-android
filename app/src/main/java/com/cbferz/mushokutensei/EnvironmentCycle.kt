package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import kotlin.math.sin

/**
 * Applies world-clock lighting and a deterministic local weather cycle.
 * The world clock is supplied by WorldScreen so lighting and the HUD never drift apart.
 */
class EnvironmentCycle(private val environment: Environment) {
    private val sun = DirectionalLight()
    private var daylight = 0.5f
    private var weatherElapsed = 0f
    private var weatherIndex = 0
    private val weatherNames = arrayOf("CLEAR", "MIST", "OVERCAST")

    init {
        environment.add(sun)
        applyLighting(daylight)
    }

    fun update(delta: Float, worldClock: Float): String {
        weatherElapsed += delta.coerceAtLeast(0f)
        while (weatherElapsed >= 85f) {
            weatherElapsed -= 85f
            weatherIndex = (weatherIndex + 1) % weatherNames.size
        }
        daylight = (0.5f + 0.5f * sin(worldClock / 45f)).coerceIn(0f, 1f)
        applyLighting(daylight)
        return weatherNames[weatherIndex]
    }

    private fun applyLighting(level: Float) {
        val weatherLight = when (weatherIndex) {
            1 -> 0.82f // Mist softens direct sunlight.
            2 -> 0.90f // Overcast skies reduce contrast.
            else -> 1f
        }
        val strength = (0.18f + level * 0.72f) * weatherLight
        val ambient = Color(
            0.16f + level * 0.52f,
            0.19f + level * 0.53f,
            0.28f + level * 0.48f,
            1f
        )
        when (weatherIndex) {
            1 -> ambient.mul(0.76f, 0.79f, 0.84f, 1f)
            2 -> ambient.mul(0.88f, 0.90f, 0.94f, 1f)
        }
        environment.set(ColorAttribute(ColorAttribute.AmbientLight, ambient))

        val sunColor = if (level < 0.22f) {
            Color(0.28f, 0.34f, 0.52f, 1f)
        } else {
            Color(1f, 0.88f, 0.68f, 1f)
        }
        sun.set(
            sunColor.r * strength,
            sunColor.g * strength,
            sunColor.b * strength,
            -0.65f,
            -0.8f,
            -0.25f
        )
    }

    fun skyColor(): Color {
        val color = Color(
            0.035f + daylight * 0.43f,
            0.055f + daylight * 0.56f,
            0.12f + daylight * 0.68f,
            1f
        )
        when (weatherIndex) {
            1 -> color.mul(0.72f, 0.78f, 0.86f, 1f)
            2 -> color.mul(0.88f, 0.90f, 0.96f, 1f)
        }
        return color
    }

    fun weatherLabel(): String = weatherNames[weatherIndex]
}
