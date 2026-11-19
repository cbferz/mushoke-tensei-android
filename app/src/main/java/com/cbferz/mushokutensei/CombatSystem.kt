package com.cbferz.mushokutensei

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.VertexAttributes
import com.badlogic.gdx.graphics.g3d.Environment
import com.badlogic.gdx.graphics.g3d.Material
import com.badlogic.gdx.graphics.g3d.Model
import com.badlogic.gdx.graphics.g3d.ModelBatch
import com.badlogic.gdx.graphics.g3d.ModelInstance
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder
import com.badlogic.gdx.math.Vector3
import kotlin.math.max
import kotlin.math.min

/** Runtime combat loop with roaming wisps, homing pursuit, mana, and visible projectiles. */
internal class CombatSystem {
    private data class Enemy(val position: Vector3, var hp: Float, val model: ModelInstance)
    private data class Bolt(val position: Vector3, val velocity: Vector3, var life: Float, val model: ModelInstance)
    private val builder = ModelBuilder()
    private val usage = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
    private val enemyModel: Model = builder.createSphere(1.15f,1.15f,1.15f,16,16,
        Material(ColorAttribute.createDiffuse(Color(.42f,.12f,.72f,1f))),usage)
    private val boltModel: Model = builder.createSphere(.34f,.34f,.34f,12,12,
        Material(ColorAttribute.createDiffuse(Color(.22f,.82f,1f,1f))),usage)
    private val enemies = mutableListOf<Enemy>()
    private val bolts = mutableListOf<Bolt>()
    private var spawnClock = 0f
    private var castCooldown = 0f
    var mana = 100f
        private set
    var defeated = 0
        private set
    var lastMessage = "Arcane Bolt ready"
        private set

    init {
        spawn(Vector3(7f,.7f,-7f)); spawn(Vector3(-9f,.7f,6f)); spawn(Vector3(15f,.7f,10f))
    }

    fun castBolt(origin: Vector3, direction: Vector3): Boolean {
        if (castCooldown > 0f || mana < 12f) {
            lastMessage = if (mana < 12f) "Not enough mana" else "Spell recharging"
            return false
        }
        val dir = Vector3(direction).nor()
        if (dir.len2() < 0.0001f) return false
        mana -= 12f
        castCooldown = .42f
        val start = Vector3(origin).mulAdd(dir,1.1f).add(0f,1.15f,0f)
        bolts.add(Bolt(start,dir.scl(18f),2.1f,ModelInstance(boltModel)))
        lastMessage = "Arcane Bolt!"
        return true
    }

    fun update(delta: Float, player: Vector3) {
        val dt = delta.coerceIn(0f,.05f)
        mana = min(100f,mana+dt*3.4f)
        castCooldown = max(0f,castCooldown-dt)
        spawnClock += dt
        if (spawnClock >= 24f && enemies.size < 5) {
            spawnClock = 0f
            val angle = (defeated*2.17f)%6.28f
            spawn(Vector3(player.x+kotlin.math.cos(angle)*13f,.7f,player.z+kotlin.math.sin(angle)*13f))
        }
        enemies.forEach { enemy ->
            val dx=player.x-enemy.position.x; val dz=player.z-enemy.position.z
            val dist2=dx*dx+dz*dz
            if(dist2<100f && dist2>1.8f) {
                val inv=1f/kotlin.math.sqrt(dist2)
                enemy.position.add(dx*inv*dt*1.15f,0f,dz*inv*dt*1.15f)
            }
            enemy.model.transform.setToTranslation(enemy.position)
        }
        val iterator=bolts.iterator()
        while(iterator.hasNext()) {
            val bolt=iterator.next()
            bolt.position.mulAdd(bolt.velocity,dt); bolt.life-=dt
            bolt.model.transform.setToTranslation(bolt.position)
            val hit=enemies.firstOrNull { e ->
                val dx=e.position.x-bolt.position.x; val dy=e.position.y+.2f-bolt.position.y
                val dz=e.position.z-bolt.position.z
                dx*dx+dy*dy+dz*dz<1.25f
            }
            if(hit!=null) {
                hit.hp-=45f; bolt.life=0f
                if(hit.hp<=0f) { enemies.remove(hit); defeated++; lastMessage="Wisp defeated • +1" }
                else lastMessage="Arcane hit • "+hit.hp.toInt()+" HP left"
            }
            if(bolt.life<=0f) iterator.remove()
        }
    }

    fun render(batch: ModelBatch, environment: Environment) {
        enemies.forEach { batch.render(it.model,environment) }
        bolts.forEach { batch.render(it.model,environment) }
    }
    fun dispose() { enemyModel.dispose(); boltModel.dispose(); enemies.clear(); bolts.clear() }
    private fun spawn(position: Vector3) { enemies.add(Enemy(position,90f,ModelInstance(enemyModel))) }
}
