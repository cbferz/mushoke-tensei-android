package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Time-of-day lighting, atmospheric fog and a deterministic weather cycle.
 * The same world clock drives the sky, directional light and fog so distant
 * scenery blends into the horizon instead of ending at a hard draw-distance edge.
 */
class EnvironmentCycle(private val environment: Environment) {
    private val sun = DirectionalLight()
    private var daylight = 0.5f
    private var weatherElapsed = 0f
    private var weatherIndex = 0
    private val weatherNames = arrayOf("CLEAR", "MIST", "OVERCAST")

    init {
        environment.add(sun)
        applyLighting(daylight, 0f)
    }

    fun update(delta: Float, worldClock: Float): String {
        weatherElapsed += delta.coerceAtLeast(0f)
        while (weatherElapsed >= 85f) {
            weatherElapsed -= 85f
            weatherIndex = (weatherIndex + 1) % weatherNames.size
        }
        // A complete day/night cycle is long enough to be noticed while exploring,
        // while the sine curve avoids abrupt lighting changes at dawn and dusk.
        daylight = (0.5f + 0.5f * sin(worldClock / 45f)).coerceIn(0f, 1f)
        applyLighting(daylight, worldClock)
        return weatherNames[weatherIndex]
    }

    private fun applyLighting(level: Float, worldClock: Float) {
        val weatherLight = when (weatherIndex) {
            1 -> 0.76f
            2 -> 0.86f
            else -> 1f
        }
        val strength = (0.12f + level * 0.78f) * weatherLight

        val night = 1f - level
        val warmHorizon = (1f - kotlin.math.abs(level - 0.5f) * 2.8f).coerceIn(0f, 1f)
        val ambient = Color(
            0.105f + level * 0.43f,
            0.125f + level * 0.45f,
            0.205f + level * 0.43f,
            1f
        )
        ambient.lerp(Color(0.32f, 0.19f, 0.13f, 1f), warmHorizon * 0.30f)
        ambient.lerp(Color(0.035f, 0.055f, 0.12f, 1f), night * 0.30f)

        when (weatherIndex) {
            1 -> ambient.mul(0.78f, 0.82f, 0.90f, 1f)
            2 -> ambient.mul(0.88f, 0.90f, 0.96f, 1f)
        }
        environment.set(ColorAttribute(ColorAttribute.AmbientLight, ambient))

        val sunColor = Color(1f, 0.91f, 0.76f, 1f)
            .lerp(Color(1f, 0.55f, 0.32f, 1f), warmHorizon * 0.65f)
            .lerp(Color(0.25f, 0.34f, 0.58f, 1f), night * 0.78f)
        val angle = worldClock / 45f * PI.toFloat()
        val sunX = -cos(angle) * 0.52f
        val sunZ = -sin(angle) * 0.52f
        val sunY = -(0.24f + level * 0.72f)
        sun.set(
            sunColor.r * strength,
            sunColor.g * strength,
            sunColor.b * strength,
            sunX,
            sunY,
            sunZ
        )

        // libGDX's default 3D shader consumes the fog attribute. This gives the
        // valley atmospheric perspective and hides the edge of streamed terrain.
        val fog = skyColor()
        when (weatherIndex) {
            1 -> fog.lerp(Color(0.58f, 0.65f, 0.72f, 1f), 0.28f)
            2 -> fog.lerp(Color(0.34f, 0.39f, 0.48f, 1f), 0.20f)
        }
        environment.set(ColorAttribute(ColorAttribute.Fog, fog))
    }

    fun skyColor(): Color {
        val color = Color(
            0.025f + daylight * 0.40f,
            0.040f + daylight * 0.51f,
            0.105f + daylight * 0.62f,
            1f
        )
        val horizon = (1f - kotlin.math.abs(daylight - 0.5f) * 2.6f).coerceIn(0f, 1f)
        color.lerp(Color(0.88f, 0.43f, 0.23f, 1f), horizon * 0.20f)
        when (weatherIndex) {
            1 -> color.mul(0.72f, 0.79f, 0.88f, 1f)
            2 -> color.mul(0.84f, 0.88f, 0.96f, 1f)
        }
        return color
    }

    fun weatherLabel(): String = weatherNames[weatherIndex]
}
