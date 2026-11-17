package com.cbferz.mushokutensei

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.ScreenAdapter
import com.badlogic.gdx.graphics.GL20
import com.badlogic.gdx.graphics.PerspectiveCamera
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Vector3

class MushokuGame : Game() {
    override fun create() {
        setScreen(PrototypeScene())
    }
}

/**
 * Minimal 3D runtime smoke test. It deliberately uses primitive geometry;
 * final character and environment assets are introduced in later milestones.
 */
private class PrototypeScene : ScreenAdapter() {
    private val modelBatch = ModelBatch()
    private val environment = Environment()
    private val camera = PerspectiveCamera(
        GameConfig.CAMERA_FIELD_OF_VIEW_DEGREES,
        Gdx.graphics.width.toFloat(),
        Gdx.graphics.height.toFloat()
    )

    private val models = mutableListOf<Model>()
    private val instances = mutableListOf<ModelInstance>()

    override fun show() {
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST)
        Gdx.gl.glClearColor(0.48f, 0.68f, 0.82f, 1f)

        environment.set(ColorAttribute(ColorAttribute.AmbientLight, 0.72f, 0.72f, 0.72f, 1f))
        environment.add(
            DirectionalLight().set(
                0.85f, 0.82f, 0.75f,
                -1f, -0.8f, -0.25f
            )
        )

        val builder = ModelBuilder()
        val ground = builder.createBox(
            24f, 0.2f, 24f,
            Material(ColorAttribute.createDiffuse(Color(0.24f, 0.42f, 0.23f, 1f))),
            VertexAttributes.Usage.Position or VertexAttributes.Usage.Normal
        )
        val torso = builder.createBox(
            0.75f, 1.15f, 0.42f,
            Material(ColorAttribute.createDiffuse(Color(0.22f, 0.28f, 0.68f, 1f))),
            VertexAttributes.Usage.Position or VertexAttributes.Usage.Normal
        )
        val head = builder.createBox(
            0.42f, 0.42f, 0.42f,
            Material(ColorAttribute.createDiffuse(Color(0.82f, 0.68f, 0.55f, 1f))),
            VertexAttributes.Usage.Position or VertexAttributes.Usage.Normal
        )

        models += listOf(ground, torso, head)

        instances += ModelInstance(ground).apply { transform.setToTranslation(0f, -0.1f, 0f) }
        instances += ModelInstance(torso).apply { transform.setToTranslation(0f, 0.78f, 0f) }
        instances += ModelInstance(head).apply { transform.setToTranslation(0f, 1.58f, 0f) }

        updateCamera(Gdx.graphics.width, Gdx.graphics.height)
    }

    private fun updateCamera(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        camera.viewportWidth = width.toFloat()
        camera.viewportHeight = height.toFloat()
        camera.position.set(4.5f, 4.2f, 7f)
        camera.lookAt(Vector3(0f, 0.9f, 0f))
        camera.near = GameConfig.CAMERA_NEAR_PLANE
        camera.far = GameConfig.CAMERA_FAR_PLANE
        camera.update()
    }

    override fun render(delta: Float) {
        Gdx.gl.glViewport(0, 0, Gdx.graphics.width, Gdx.graphics.height)
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)

        camera.update()
        modelBatch.begin(camera)
        instances.forEach { modelBatch.render(it, environment) }
        modelBatch.end()
    }

    override fun resize(width: Int, height: Int) {
        updateCamera(width, height)
    }

    override fun dispose() {
        modelBatch.dispose()
        models.forEach(Model::dispose)
        models.clear()
        instances.clear()
    }
}
