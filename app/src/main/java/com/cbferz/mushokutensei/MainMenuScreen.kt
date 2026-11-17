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

internal class MainMenuScreen(private val game: MushokuGame) : ScreenAdapter() {
    private val camera = OrthographicCamera()
    private val batch = SpriteBatch()
    private val shapes = ShapeRenderer()
    private val font = BitmapFont()
    private var disposed = false
    private var buttonLeft = 0f
    private var buttonBottom = 0f
    private var buttonWidth = 0f
    private var buttonHeight = 0f

    private val input = object : InputAdapter() {
        override fun touchDown(screenX: Int, screenY: Int, pointer: Int, button: Int): Boolean {
            val x = screenX.toFloat()
            val y = Gdx.graphics.height - screenY.toFloat()
            if (x in buttonLeft..(buttonLeft + buttonWidth) &&
                y in buttonBottom..(buttonBottom + buttonHeight)
            ) {
                game.startNewGame()
                return true
            }
            return true
        }
    }

    override fun show() {
        Gdx.input.inputProcessor = input
        resize(Gdx.graphics.width, Gdx.graphics.height)
    }

    override fun resize(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        camera.setToOrtho(false, width.toFloat(), height.toFloat())
        camera.update()
        buttonWidth = width * 0.42f
        buttonHeight = height * 0.12f
        buttonLeft = (width - buttonWidth) / 2f
        buttonBottom = height * 0.27f
    }

    override fun render(delta: Float) {
        Gdx.gl.glClearColor(0.035f, 0.055f, 0.09f, 1f)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)

        shapes.projectionMatrix = camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color = Color(0.08f, 0.13f, 0.19f, 1f)
        shapes.rect(0f, 0f, Gdx.graphics.width.toFloat(), Gdx.graphics.height.toFloat())
        shapes.color = Color(0.16f, 0.34f, 0.39f, 1f)
        shapes.rect(buttonLeft, buttonBottom, buttonWidth, buttonHeight)
        shapes.end()

        batch.projectionMatrix = camera.combined
        batch.begin()
        font.data.setScale((Gdx.graphics.height / 430f).coerceIn(1.1f, 2.2f))
        font.color = Color(0.88f, 0.94f, 0.96f, 1f)
        val title = "MUSHOKU TENSEI"
        val titleWidth = font.capHeight * title.length * 0.72f
        font.draw(batch, title, (Gdx.graphics.width - titleWidth) / 2f, Gdx.graphics.height * 0.72f)
        font.data.setScale((Gdx.graphics.height / 720f).coerceIn(0.8f, 1.2f))
        val subtitle = "ANOTHER WORLD"
        font.draw(batch, subtitle, Gdx.graphics.width * 0.5f - 55f, Gdx.graphics.height * 0.63f)
        font.data.setScale((Gdx.graphics.height / 520f).coerceIn(1f, 1.5f))
        val action = "НАЧАТЬ ПУТЕШЕСТВИЕ"
        font.draw(batch, action, buttonLeft + buttonWidth * 0.12f, buttonBottom + buttonHeight * 0.62f)
        font.data.setScale(0.85f)
        font.color = Color(0.62f, 0.7f, 0.76f, 1f)
        font.draw(batch, "3D RPG  •  OFFLINE", 18f, 28f)
        batch.end()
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
