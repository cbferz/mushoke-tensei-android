package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx

data class SaveData(
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val mana: Float = 100f,
    val collectedSeeds: Int = 0,
    val questStage: Int = 0
)

object LocalSave {
    private const val FILE = "mushoku_tensei_save_v1"

    fun load(): SaveData {
        val prefs = Gdx.app.getPreferences(FILE)
        return SaveData(
            playerX = prefs.getFloat("player_x", 0f),
            playerZ = prefs.getFloat("player_z", 0f),
            mana = prefs.getFloat("mana", 100f).coerceIn(0f, 100f),
            collectedSeeds = prefs.getInteger("seeds", 0).coerceIn(0, 3),
            questStage = prefs.getInteger("quest_stage", 0).coerceIn(0, 2)
        )
    }

    fun store(data: SaveData) {
        Gdx.app.getPreferences(FILE).apply {
            putFloat("player_x", data.playerX)
            putFloat("player_z", data.playerZ)
            putFloat("mana", data.mana.coerceIn(0f, 100f))
            putInteger("seeds", data.collectedSeeds.coerceIn(0, 3))
            putInteger("quest_stage", data.questStage.coerceIn(0, 2))
            flush()
        }
    }
}
