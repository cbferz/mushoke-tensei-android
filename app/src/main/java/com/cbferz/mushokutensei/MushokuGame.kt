package com.cbferz.mushokutensei

import com.badlogic.gdx.Application
import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.GL20

class MushokuGame : Game() {
    private var firstFrameLogged = false

    override fun create() {
        Gdx.app.logLevel = Application.LOG_DEBUG
        CrashLog.stage("Game.create() on GL thread")
        CrashLog.stage("AETHER_BUILD=0.3.1 / reflection-safe-release")
        logGlInfo()
        guarded("create menu") { setScreen(MainMenuScreen(this)) }
        CrashLog.stage(CrashLog.STAGE_READY)
    }

    override fun render() {
        guarded("render") {
            super.render()
            if (!firstFrameLogged) {
                firstFrameLogged = true
                CrashLog.stage("first frame rendered")
            }
            drainGlErrors("frame")
        }
    }

    fun startNewGame() = guarded("start new game") { switchTo { WorldScreen(this) } }
    fun continueGame() = guarded("continue game") { switchTo { WorldScreen(this) } }
    fun returnToMenu() = guarded("return to menu") { switchTo { MainMenuScreen(this) } }

    private fun switchTo(factory: () -> com.badlogic.gdx.Screen) {
        CrashLog.stage("switching screen")
        setScreen(factory())
        CrashLog.stage("screen shown")
    }

    /** Any exception on the GL thread is reported with its full stack trace, never swallowed. */
    private inline fun guarded(what: String, block: () -> Unit) {
        try {
            block()
        } catch (error: Throwable) {
            CrashLog.fatal("Game.$what failed", error)
        }
    }

    private fun logGlInfo() {
        try {
            CrashLog.stage("GL_VENDOR=${Gdx.gl.glGetString(GL20.GL_VENDOR)}")
            CrashLog.stage("GL_RENDERER=${Gdx.gl.glGetString(GL20.GL_RENDERER)}")
            CrashLog.stage("GL_VERSION=${Gdx.gl.glGetString(GL20.GL_VERSION)}")
            CrashLog.stage("GLSL=${Gdx.gl.glGetString(GL20.GL_SHADING_LANGUAGE_VERSION)}")
            CrashLog.stage("surface=${Gdx.graphics.width}x${Gdx.graphics.height}")
        } catch (error: Throwable) {
            CrashLog.error("Could not query OpenGL info", error)
        }
        drainGlErrors("startup")
    }

    private fun drainGlErrors(where: String) {
        var guard = 0
        while (guard++ < 8) {
            val code = Gdx.gl.glGetError()
            if (code == GL20.GL_NO_ERROR) return
            CrashLog.warn("OpenGL error 0x${Integer.toHexString(code)} after $where")
        }
    }
}
