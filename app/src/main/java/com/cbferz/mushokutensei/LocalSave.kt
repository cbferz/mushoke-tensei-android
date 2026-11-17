package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx

data class SaveData(
    val playerX:Float=0f,
    val playerZ:Float=0f,
    val mana:Float=100f,
    val collectedSeeds:Int=0,
    val questStage:Int=0,
    val health:Float=100f,
    val potions:Int=3,
    val experience:Int=0,
    val level:Int=1,
    val dayClock:Float=0f
)

object LocalSave{
    private const val FILE="aether_valley_save_v2"
    fun load():SaveData{
        val p=Gdx.app.getPreferences(FILE)
        return SaveData(
            playerX=p.getFloat("player_x",0f).coerceIn(-10000f,10000f),
            playerZ=p.getFloat("player_z",0f).coerceIn(-10000f,10000f),
            mana=p.getFloat("mana",100f).coerceIn(0f,100f),
            collectedSeeds=p.getInteger("crystals",0).coerceIn(0,6),
            questStage=p.getInteger("quest_stage",0).coerceIn(0,2),
            health=p.getFloat("health",100f).coerceIn(0f,100f),
            potions=p.getInteger("potions",3).coerceIn(0,99),
            experience=p.getInteger("experience",0).coerceAtLeast(0),
            level=p.getInteger("level",1).coerceIn(1,99),
            dayClock=p.getFloat("day_clock",0f).coerceAtLeast(0f)
        )
    }
    fun store(data:SaveData){
        Gdx.app.getPreferences(FILE).apply{
            putFloat("player_x",data.playerX.coerceIn(-10000f,10000f))
            putFloat("player_z",data.playerZ.coerceIn(-10000f,10000f))
            putFloat("mana",data.mana.coerceIn(0f,100f))
            putInteger("crystals",data.collectedSeeds.coerceIn(0,6))
            putInteger("quest_stage",data.questStage.coerceIn(0,2))
            putFloat("health",data.health.coerceIn(0f,100f))
            putInteger("potions",data.potions.coerceIn(0,99))
            putInteger("experience",data.experience.coerceAtLeast(0))
            putInteger("level",data.level.coerceIn(1,99))
            putFloat("day_clock",data.dayClock.coerceAtLeast(0f))
            flush()
        }
    }
    fun clear(){Gdx.app.getPreferences(FILE).clear();Gdx.app.getPreferences(FILE).flush()}
}
