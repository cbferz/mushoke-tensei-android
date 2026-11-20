package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import kotlin.math.min

/**
 * Atmospheric landscape menu. Everything is drawn with libGDX primitives so
 * the screen stays offline, lightweight and compatible with the mobile renderer.
 */
internal class MainMenuScreen(private val game: MushokuGame) : ScreenAdapter() {
    private val camera = OrthographicCamera()
    private val batch = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val font = BitmapFont()
    private var disposed = false
    private var continueRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var newRect = floatArrayOf(0f, 0f, 0f, 0f)
    private var buttonTextScale = 1f

    private val ink = Color(0.025f, 0.045f, 0.075f, 1f)
    private val deepBlue = Color(0.035f, 0.085f, 0.13f, 1f)
    private val teal = Color(0.12f, 0.48f, 0.52f, 1f)
    private val pale = Color(0.84f, 0.91f, 0.91f, 1f)
    private val muted = Color(0.48f, 0.62f, 0.67f, 1f)
    private val gold = Color(0.83f, 0.66f, 0.38f, 1f)

    private val input = object : InputAdapter() {
        override fun touchDown(sx: Int, sy: Int, pointer: Int, button: Int): Boolean {
            val x = sx.toFloat()
            val y = Gdx.graphics.height - sy.toFloat()
            when {
                inside(x, y, continueRect) -> game.continueGame()
                inside(x, y, newRect) -> {
                    LocalSave.clear()
                    game.startNewGame()
                }
            }
            return true
        }
    }

    private fun inside(x: Float, y: Float, r: FloatArray) =
        x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]

    override fun show() {
        Gdx.input.inputProcessor = input
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    override fun resize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        camera.setToOrtho(false, w.toFloat(), h.toFloat())
        camera.update()
        val short = min(w, h).toFloat()
        val buttonW = (w * 0.31f).coerceIn(short * 0.43f, short * 0.78f)
        val buttonH = (h * 0.105f).coerceIn(54f, 82f)
        val left = w * 0.60f
        continueRect = floatArrayOf(left, h * 0.39f, buttonW, buttonH)
        newRect = floatArrayOf(left, h * 0.245f, buttonW, buttonH)
        buttonTextScale = (short / 500f).coerceIn(0.9f, 1.35f)
    }

    override fun render(delta: Float) {
        val w = Gdx.graphics.width.toFloat()
        val h = Gdx.graphics.height.toFloat()
        Gdx.gl.glClearColor(ink.r, ink.g, ink.b, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)

        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        // Layered dusk sky.
        shapes.color = Color(0.055f, 0.13f, 0.19f, 1f)
        shapes.rect(0f, 0f, w, h)
        shapes.color = Color(0.075f, 0.19f, 0.24f, 1f)
        shapes.rect(0f, h * 0.42f, w * 0.56f, h * 0.58f)
        shapes.color = Color(0.10f, 0.25f, 0.28f, 1f)
        shapes.rect(0f, h * 0.31f, w * 0.56f, h * 0.11f)

        // Distant ridgelines and valley silhouette.
        shapes.color = Color(0.055f, 0.12f, 0.17f, 1f)
        shapes.triangle(0f, h * .30f, w * .17f, h * .78f, w * .37f, h * .30f)
        shapes.triangle(w * .16f, h * .30f, w * .36f, h * .67f, w * .58f, h * .30f)
        shapes.color = Color(0.035f, 0.085f, 0.12f, 1f)
        shapes.triangle(0f, h * .24f, w * .22f, h * .55f, w * .43f, h * .24f)
        shapes.triangle(w * .22f, h * .24f, w * .43f, h * .48f, w * .60f, h * .24f)

        // Castle silhouette on the ridge.
        val castleX = w * .245f
        val castleY = h * .34f
        shapes.color = Color(0.025f, 0.055f, 0.085f, 1f)
        shapes.rect(castleX, castleY, w * .12f, h * .19f)
        shapes.rect(castleX - w * .018f, castleY, w * .035f, h * .25f)
        shapes.rect(castleX + w * .103f, castleY, w * .035f, h * .25f)
        shapes.triangle(castleX - w * .018f, castleY + h * .25f, castleX, castleY + h * .25f, castleX - w * .009f, castleY + h * .31f)
        shapes.triangle(castleX + w * .103f, castleY + h * .25f, castleX + w * .138f, castleY + h * .25f, castleX + w * .121f, castleY + h * .31f)
        shapes.color = gold
        shapes.rect(castleX + w * .056f, castleY + h * .035f, w * .009f, h * .055f)

        // Moon and sparse stars.
        shapes.color = Color(0.83f, 0.79f, 0.66f, 0.92f)
        shapes.circle(w * .43f, h * .79f, h * .055f, 48)
        shapes.color = Color(0.075f, 0.19f, 0.24f, 1f)
        shapes.circle(w * .447f, h * .805f, h * .052f, 48)
        shapes.color = Color(0.75f, 0.82f, 0.78f, 0.75f)
        val stars = arrayOf(
            floatArrayOf(.07f,.83f), floatArrayOf(.14f,.91f), floatArrayOf(.23f,.86f),
            floatArrayOf(.33f,.94f), floatArrayOf(.51f,.88f), floatArrayOf(.48f,.69f),
            floatArrayOf(.08f,.66f), floatArrayOf(.39f,.58f), floatArrayOf(.19f,.73f)
        )
        for (s in stars) shapes.circle(w * s[0], h * s[1], (h * .0022f).coerceAtLeast(1.5f), 8)

        // Foreground ridge.
        shapes.color = Color(0.025f, 0.065f, 0.085f, 1f)
        shapes.triangle(0f, 0f, w * .56f, h * .27f, w * .56f, 0f)
        shapes.rect(0f, 0f, w * .56f, h * .06f)

        // Right-side menu panel, separated from the illustrated title area.
        shapes.color = Color(0.018f, 0.04f, 0.065f, 0.96f)
        shapes.rect(w * .56f, 0f, w * .44f, h)
        shapes.color = Color(0.13f, 0.34f, 0.39f, 1f)
        shapes.rect(w * .56f, h * .985f, w * .44f, h * .015f)

        drawButton(continueRect, true)
        drawButton(newRect, false)
        shapes.end()

        batch.projectionMatrix = camera.combined
        batch.begin()
        font.color = pale
        font.data.setScale((h / 260f).coerceIn(1.8f, 3.2f))
        font.draw(batch, "AETHER", w * .075f, h * .76f)
        font.data.setScale((h / 260f).coerceIn(1.8f, 3.2f))
        font.color = gold
        font.draw(batch, "VALLEY", w * .075f, h * .65f)

        font.data.setScale((h / 500f).coerceIn(.85f, 1.15f))
        font.color = pale
        font.draw(batch, "AN OFFLINE FANTASY ADVENTURE", w * .078f, h * .575f)
        font.color = muted
        font.draw(batch, "THE VALLEY REMEMBERS YOUR JOURNEY", w * .078f, h * .535f)

        font.color = gold
        font.data.setScale((h / 620f).coerceIn(.72f, .95f))
        font.draw(batch, "A NEW WORLD AWAITS", w * .60f, h * .79f)
        font.color = pale
        font.data.setScale((h / 360f).coerceIn(1.1f, 1.45f))
        font.draw(batch, "YOUR ADVENTURE", w * .60f, h * .72f)
        font.color = muted
        font.data.setScale((h / 650f).coerceIn(.72f, .92f))
        font.draw(batch, "Continue where you left off, or begin again.", w * .60f, h * .665f)

        font.color = pale
        font.data.setScale(buttonTextScale)
        font.draw(batch, "CONTINUE ADVENTURE", continueRect[0] + 22f, continueRect[1] + continueRect[3] * .59f)
        font.color = Color(0.78f, 0.84f, 0.87f, 1f)
        font.draw(batch, "NEW GAME", newRect[0] + 22f, newRect[1] + newRect[3] * .59f)

        font.color = Color(0.35f, 0.48f, 0.54f, 1f)
        font.data.setScale(.72f)
        font.draw(batch, "VERSION 0.3.1  •  LOCAL SAVE  •  OFFLINE", w * .60f, h * .075f)
        font.draw(batch, "© AETHER VALLEY", w * .075f, h * .055f)
        batch.end()
    }

    private fun drawButton(rect: FloatArray, primary: Boolean) {
        val x = rect[0]; val y = rect[1]; val bw = rect[2]; val bh = rect[3]
        shapes.color = if (primary) Color(0.10f, 0.32f, 0.38f, 1f) else Color(0.055f, 0.12f, 0.17f, 1f)
        shapes.rect(x, y, bw, bh)
        shapes.color = if (primary) Color(0.27f, 0.62f, 0.62f, 1f) else Color(0.20f, 0.34f, 0.39f, 1f)
        shapes.rect(x, y + bh - 3f, bw, 3f)
        shapes.color = Color(0.28f, 0.43f, 0.47f, 1f)
        shapes.rect(x, y, 2f, bh)
        shapes.color = gold
        shapes.rect(x + 17f, y + bh * .28f, 3f, bh * .44f)
    }

    override fun hide() = dispose()

    override fun dispose() {
        if (disposed) return
        disposed = true
        batch.dispose()
        shapes.dispose()
        font.dispose()
    }
}
