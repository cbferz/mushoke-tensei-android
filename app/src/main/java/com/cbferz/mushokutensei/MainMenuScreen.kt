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

internal class MainMenuScreen(private val game:MushokuGame):ScreenAdapter(){
    private val camera=OrthographicCamera()
    private val batch=SpriteBatch()
    private val shapes=ShapeRenderer()
    private val font=BitmapFont()
    private var disposed=false
    private var continueRect=floatArrayOf(0f,0f,0f,0f)
    private var newRect=floatArrayOf(0f,0f,0f,0f)
    private val input=object:InputAdapter(){
        override fun touchDown(sx:Int,sy:Int,pointer:Int,button:Int):Boolean{
            val x=sx.toFloat();val y=Gdx.graphics.height-sy.toFloat()
            if(inside(x,y,continueRect))game.continueGame()
            else if(inside(x,y,newRect)){LocalSave.clear();game.startNewGame()}
            return true
        }
    }
    private fun inside(x:Float,y:Float,r:FloatArray)=x>=r[0]&&x<=r[0]+r[2]&&y>=r[1]&&y<=r[1]+r[3]
    override fun show(){Gdx.input.inputProcessor=input;resize(Gdx.graphics.width,Gdx.graphics.height)}
    override fun resize(w:Int,h:Int){
        if(w<=0||h<=0)return
        camera.setToOrtho(false,w.toFloat(),h.toFloat());camera.update()
        val bw=w*.36f;val bh=h*.11f
        continueRect=floatArrayOf((w-bw)/2f,h*.34f,bw,bh)
        newRect=floatArrayOf((w-bw)/2f,h*.18f,bw,bh)
    }
    override fun render(delta:Float){
        Gdx.gl.glClearColor(.025f,.045f,.08f,1f);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT or GL20.GL_DEPTH_BUFFER_BIT)
        shapes.projectionMatrix=camera.combined;shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.035f,.07f,.12f,1f);shapes.rect(0f,0f,Gdx.graphics.width.toFloat(),Gdx.graphics.height.toFloat())
        shapes.color=Color(.08f,.18f,.25f,1f);shapes.rect(0f,Gdx.graphics.height*.52f,Gdx.graphics.width.toFloat(),Gdx.graphics.height*.48f)
        shapes.color=Color(.11f,.3f,.38f,1f);shapes.circle(Gdx.graphics.width*.5f,Gdx.graphics.height*.59f,Gdx.graphics.height*.17f)
        shapes.color=Color(.04f,.1f,.16f,1f);shapes.circle(Gdx.graphics.width*.5f,Gdx.graphics.height*.59f,Gdx.graphics.height*.135f)
        shapes.color=Color(.12f,.36f,.43f,1f);shapes.rect(continueRect[0],continueRect[1],continueRect[2],continueRect[3])
        shapes.color=Color(.15f,.2f,.29f,1f);shapes.rect(newRect[0],newRect[1],newRect[2],newRect[3]);shapes.end()
        batch.projectionMatrix=camera.combined;batch.begin()
        font.color=Color(.9f,.96f,1f,1f);font.data.setScale((Gdx.graphics.height/260f).coerceIn(1.3f,2.4f))
        font.draw(batch,"AETHER VALLEY",Gdx.graphics.width*.5f-125f,Gdx.graphics.height*.83f)
        font.data.setScale(1f);font.color=Color(.62f,.78f,.86f,1f)
        font.draw(batch,"AN OFFLINE FANTASY ADVENTURE",Gdx.graphics.width*.5f-112f,Gdx.graphics.height*.75f)
        font.color=Color.WHITE;font.draw(batch,"CONTINUE ADVENTURE",continueRect[0]+20f,continueRect[1]+continueRect[3]*.62f)
        font.color=Color(.82f,.86f,.92f,1f);font.draw(batch,"NEW GAME",newRect[0]+20f,newRect[1]+newRect[3]*.62f)
        font.color=Color(.55f,.64f,.72f,1f);font.data.setScale(.78f)
        font.draw(batch,"THIRD-PERSON 3D  •  LOCAL SAVE  •  NO INTERNET",18f,24f);batch.end()
    }
    override fun hide(){dispose()}
    override fun dispose(){if(disposed)return;disposed=true;batch.dispose();shapes.dispose();font.dispose()}
}
