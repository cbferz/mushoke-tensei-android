package com.cbferz.mushokutensei

import com.badlogic.gdx.Game

class MushokuGame:Game(){
    override fun create(){setScreen(MainMenuScreen(this))}
    fun startNewGame(){setScreen(WorldScreen(this))}
    fun continueGame(){setScreen(WorldScreen(this))}
    fun returnToMenu(){setScreen(MainMenuScreen(this))}
}
