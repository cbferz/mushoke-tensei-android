package com.cbferz.mushokutensei

import com.badlogic.gdx.Gdx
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
import net.mgsx.gltf.loaders.glb.GLBLoader
import net.mgsx.gltf.scene3d.scene.Scene
import net.mgsx.gltf.scene3d.scene.SceneAsset
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import java.util.Random

/**
 * Data-driven NPC population. Rudeus is deliberately not part of this roster:
 * the player owns the only controllable character.
 *
 * Character-specific GLB files are loaded when supplied in assets/characters.
 * The generated stylized rig is a visible fallback until a redistributable,
 * rigged character model is added for that character.
 */
internal class NPCSystem(
    private val builder: ModelBuilder,
    private val blocked: (Float, Float, Float) -> Boolean,
    private val onPlayerHit: (Float) -> Unit
) {
    enum class Disposition { FRIENDLY, NEUTRAL, HOSTILE }
    private enum class State { IDLE, WANDER, FOLLOW, CHASE, RETURN }

    data class Definition(
        val name: String,
        val role: String,
        val disposition: Disposition,
        val home: Vector3,
        val bodyColor: String,
        val hairColor: String,
        val modelPath: String,
        val lines: List<String>
    )

    private data class Appearance(val body: Model, val head: Model, val hair: Model)
    private data class Actor(
        val definition: Definition,
        val position: Vector3,
        val target: Vector3,
        val body: ModelInstance?,
        val head: ModelInstance?,
        val hair: ModelInstance?,
        val asset: SceneAsset?,
        val scene: Scene?,
        var state: State = State.IDLE,
        var timer: Float = 0f,
        var attackCooldown: Float = 0f,
        var dialogueIndex: Int = 0,
        var hasMetPlayer: Boolean = false
    )

    private val usage = VertexAttributes.Usage.Position.toLong() or VertexAttributes.Usage.Normal.toLong()
    private val appearances = linkedMapOf<String, Appearance>()
    private val actors = mutableListOf<Actor>()
    private val random = Random(731942L)
    private var playerDamageCooldown = 0f
    var hostileCount: Int = 0
        private set
    val totalCount: Int get() = actors.size

    init {
        definitions().forEach { definition -> actors.add(createActor(definition)) }
        hostileCount = actors.count { it.definition.disposition == Disposition.HOSTILE }
    }

    private fun definitions(): List<Definition> {
        val friendly = Disposition.FRIENDLY
        val neutral = Disposition.NEUTRAL
        val hostile = Disposition.HOSTILE
        fun d(name: String, role: String, side: Disposition, x: Float, z: Float,
              body: String, hair: String, slug: String, vararg lines: String) =
            Definition(name, role, side, Vector3(x, 0f, z), body, hair,
                "characters/$slug.glb", lines.toList())

        return listOf(
            d("Roxy Migurdia","Mage",friendly,5f,1f,"526A9B","6A9DCE","roxy",
                "A good mage observes before casting.","Your mana is a resource. Use it carefully."),
            d("Sylphiette","Healer and mage",friendly,11f,4f,"789B72","D5D8D0","sylphie",
                "The village is peaceful today.","I can help you prepare before the next journey."),
            d("Eris Boreas Greyrat","Swordswoman",friendly,8f,8f,"9D343B","B94B3D","eris",
                "Keep your guard up. Training never ends.","Show me how much stronger you've become."),
            d("Zenith Greyrat","Healer",friendly,-13f,3f,"D8C6B1","C58A59","zenith",
                "Please take care of yourself.","There is always a warm meal waiting here."),
            d("Paul Greyrat","Swordsman",neutral,-17f,1f,"6E3C35","68442E","paul",
                "A real adventurer learns to read the road.","Stay alert when you leave the village."),
            d("Lilia Greyrat","Housekeeper",friendly,-11f,7f,"4D4A5E","3B302B","lilia",
                "The house is in order.","Do not forget to rest between journeys."),
            d("Norn Greyrat","Student",friendly,-8f,12f,"8A9BB7","9B7958","norn",
                "I am working hard at my studies.","I hope everyone gets along."),
            d("Aisha Greyrat","Assistant",friendly,-4f,13f,"B6A36B","80613D","aisha",
                "I can organize supplies for the journey.","Tell me if you need anything."),
            d("Ghislaine Dedoldia","Sword King",friendly,-21f,9f,"684A3C","49352D","ghislaine",
                "Watch your footing.","A swordsman must stay calm."),
            d("Ruijerd Superdia","Warrior",friendly,-25f,4f,"4B9A9B","B5D7D4","ruijerd",
                "I will protect the children.","Do not judge someone by their appearance."),
            d("Elinalise Dragonroad","Adventurer",neutral,-19f,-9f,"A78A62","E5C7A0","elinalise",
                "The road is full of interesting people.","An adventurer should know when to retreat."),
            d("Cliff Grimoire","Mage",friendly,14f,9f,"8D9DBB","D4B35D","cliff",
                "My research is progressing well.","Magic requires discipline."),
            d("Zanoba Shirone","Royal and researcher",friendly,18f,8f,"9B8B76","8B8178","zanoba",
                "I have discovered something fascinating.","Careful study can reveal hidden properties."),
            d("Julie","Craft apprentice",friendly,19f,11f,"8C765B","6B5544","julie",
                "I am still learning to craft.","One day I will make something wonderful."),
            d("Linia Dedoldia","Beastfolk student",neutral,23f,7f,"B28A64","A76B36","linia",
                "Nya! The forest is full of paths.","I can find a shortcut if you need one."),
            d("Pursena Adoldia","Beastfolk student",neutral,25f,11f,"8D725F","4C3B34","pursena",
                "I know where the good food is.","Do not expect me to work for free."),
            d("Nanahoshi Shizuka","Summoning researcher",friendly,3f,-16f,"6D5268","332B35","nanahoshi",
                "This world has rules I still do not understand.","I am looking for a way to return home."),
            d("Orsted","Dragon God",neutral,-30f,-18f,"687A8C","C9D3DE","orsted",
                "Our paths may cross again.","Do not mistake silence for hostility."),
            d("Perugius Dola","Aerial fortress lord",neutral,-34f,-12f,"7C91B7","B7C5D9","perugius",
                "The ancient spirits remember more than you think.","Prove your intentions."),
            d("Ariel Anemoi Asura","Royal",friendly,16f,-5f,"8A5B72","C9B8A2","ariel",
                "A kingdom is built on trust.","Every decision has consequences."),
            d("Luke Notos Greyrat","Knight",friendly,20f,-3f,"526E8D","A47A4F","luke",
                "I will keep the princess safe.","A good guard pays attention."),
            d("Sara","Adventurer",friendly,-10f,-22f,"6E8A9B","A9A4A0","sara",
                "The northern roads can be harsh.","We should prepare before setting out."),
            d("Heckler","Adventurer",neutral,-14f,-25f,"78604C","5B4637","heckler",
                "A job is only as good as its preparation.","Keep your party together."),
            d("Suzanne","Adventurer",friendly,-8f,-25f,"A06D67","7B5149","suzanne",
                "The guild has posted new work.","Remember to check your equipment."),
            d("Talhand","Adventurer",neutral,-5f,-28f,"6F6A61","79716A","talhand",
                "A long road calls for patience.","The tavern is a good place to hear news."),
            d("Timothy","Adventurer",friendly,-2f,-27f,"8C6D50","8D6B45","timothy",
                "We have a new expedition planned.","Watch the weather."),
            d("Gisu","Merchant and adventurer",neutral,8f,-4f,"A77B49","6C4D37","gisu",
                "I always have a useful deal.","Information is worth more than gold."),
            d("Gustav Dedoldia","Tribal chief",neutral,29f,14f,"78604B","514136","gustav",
                "My people value courage.","Respect the rules of the village."),
            d("Gyes Dedoldia","Warrior",friendly,31f,18f,"8C6548","5A4132","gyes",
                "The forest paths are watched.","You have safe passage here."),
            d("Hilda Boreas Greyrat","Noble",friendly,-18f,15f,"8C5E50","9D6B50","hilda",
                "The Boreas family remembers its duties.","Take care of the people around you."),
            d("Philip Boreas Greyrat","Noble",neutral,-22f,18f,"71554A","5C443A","philip",
                "Politics can be more dangerous than travel.","Think before you speak."),
            d("Sauros Boreas Greyrat","Noble",neutral,-26f,20f,"78614D","6C503B","sauros",
                "A family must stand together.","Do not waste the opportunities you are given."),
            d("Kishirika Kishirisu","Demon empress",neutral,35f,-17f,"815B9C","A05BB4","kishirika",
                "I can see things others cannot.","Bring me something interesting."),
            d("Alphonse","Royal attendant",friendly,15f,-9f,"5B6672","77736A","alphonse",
                "The palace staff is ready.","Please mind the formalities."),
            d("Almanfi","Guardian spirit",neutral,37f,-10f,"A8B7C7","D9E2EC","almanfi",
                "I serve the summoner.","The fortress is not open to everyone."),
            d("Jino Britts","Sword God",neutral,-36f,24f,"8A6B53","5A4637","jino",
                "A sword is an extension of its wielder.","Technique matters more than noise."),
            d("Isolte Cruel","Sword practitioner",friendly,-33f,20f,"627E9B","9EACB7","isolte",
                "Control is the heart of technique.","Practice with patience."),
            d("Nina Farion","Swordswoman",neutral,-29f,25f,"9A574C","9A4C3D","nina",
                "I will not back down from a challenge.","Strength must be earned."),
            d("Hitogami","Man-God",hostile,42f,0f,"C8C8D0","E4E4EA","hitogami",
                "You should listen to my advice.","Not every friendly face tells the truth."),
            d("Badigadi","Demon king",neutral,44f,8f,"684B9A","B1A2C6","badigadi",
                "HA HA HA! Show me your spirit.","A strong opponent is always welcome."),
            d("Atofe Rybak","Immortal demon queen",hostile,48f,14f,"74464A","A9A0A0","atofe",
                "Prove that you are strong enough.","I do not forgive weakness."),
            d("Gallus Cleaner","Assassin",hostile,47f,-8f,"41434B","26272C","gallus",
                "You should not have come here.","I work quietly."),
            d("Darius Silva Ganius","Noble",hostile,50f,-15f,"66534A","51443C","darius",
                "Power decides who gives orders.","You are in the way."),
            d("Pax Shirone","Prince",hostile,42f,20f,"79614F","5D4B40","pax",
                "You will obey my command.","I will not be humiliated again."),
            d("Auber Corvette","North God style swordsman",hostile,-45f,-15f,"78664F","5B4634","auber",
                "You cannot predict every move.","The road ends here."),
            d("Geese Nukadia","Adventurer",neutral,-40f,-20f,"92765C","6A5747","geese",
                "I know a shortcut or two.","Never trust the first story you hear."),
            d("Reida Reia","Water God style swordswoman",hostile,-48f,-8f,"566B7A","C1C9D0","reida",
                "Your movement gives you away.","A calm mind wins the exchange."),
            d("Alexander Rybak","North God",neutral,-51f,8f,"6E5548","7D695D","alexander",
                "The world is bigger than your map.","Let's see what you can do."),
            d("Randolph Marianne","Death God",neutral,-48f,18f,"454B5A","7E7F86","randolph",
                "I prefer a quiet conversation.","Do not assume I am harmless."),
            d("Vita","Mysterious entity",hostile,52f,25f,"4C4B67","27283A","vita",
                "Your memories are not always your own.","The mind can be a maze."),
            d("Doga","Warrior",neutral,38f,29f,"536F75","536B6C","doga",
                "I stand with my companions.","A steady shield protects everyone."),
            d("Kalash","Warrior",neutral,34f,32f,"6C5D4F","51473C","kalash",
                "I have travelled many roads.","Keep your camp secure."),
            d("Benedict Kingdragon","Royal",neutral,26f,-29f,"6C7E8D","B5B7B8","benedict",
                "The court has its own customs.","Diplomacy can prevent a fight."),
            d("Grabell Zafin Asura","Noble",hostile,30f,-34f,"80654D","5C4A3A","grabell",
                "The throne belongs to my house.","Do not interfere."),
            d("Pilemon Notos Greyrat","Noble",neutral,24f,-38f,"725C4B","6B5545","pilemon",
                "The Notos family has long memories.","Choose your allies carefully."),
            d("Edward Anemoi Asura","Royal",hostile,35f,-39f,"6B5D78","7C6B8A","edward",
                "You have no place in this court.","Leave before this becomes unpleasant."),
            d("Laplace","Demon God",hostile,-54f,-28f,"5A4A79","332B52","laplace",
                "The old conflict is not over.","You cannot escape the past.")
        )
    }

    private fun createActor(definition: Definition): Actor {
        var asset: SceneAsset? = null
        var scene: Scene? = null
        val file = Gdx.files.internal(definition.modelPath)
        if (file.exists()) {
            try {
                asset = GLBLoader().load(file)
                scene = Scene(asset.scene)
                val bounds = com.badlogic.gdx.math.collision.BoundingBox()
                scene.modelInstance.calculateBoundingBox(bounds)
                val height = bounds.getHeight()
                val scale = if (height > .001f) 1.75f / height else 1f
                scene.modelInstance.transform.setToScaling(scale, scale, scale)
                scene.modelInstance.transform.setTranslation(definition.home)
            } catch (error: Exception) {
                asset?.dispose()
                asset = null
                scene = null
                Gdx.app.error("AetherValley", "Unable to load NPC model: ${definition.modelPath}", error)
            }
        }

        val appearanceKey = definition.bodyColor + ":" + definition.hairColor
        val appearance = appearances.getOrPut(appearanceKey) {
            val bodyColor = Color.valueOf(definition.bodyColor)
            val hairColor = Color.valueOf(definition.hairColor)
            Appearance(
                builder.createBox(.52f,.92f,.34f, Material(ColorAttribute.createDiffuse(bodyColor)), usage),
                builder.createSphere(.34f,.34f,.34f,12,12, Material(ColorAttribute.createDiffuse(Color(.78f,.66f,.55f,1f))), usage),
                builder.createSphere(.39f,.25f,.39f,12,12, Material(ColorAttribute.createDiffuse(hairColor)), usage)
            )
        }
        val position = Vector3(definition.home)
        val body = if (scene == null) ModelInstance(appearance.body).apply {
            transform.setToTranslation(position.x, .76f, position.z)
        } else null
        val head = if (scene == null) ModelInstance(appearance.head).apply {
            transform.setToTranslation(position.x, 1.38f, position.z)
        } else null
        val hair = if (scene == null) ModelInstance(appearance.hair).apply {
            transform.setToTranslation(position.x, 1.58f, position.z)
        } else null
        val actor = Actor(definition, position, Vector3(definition.home), body, head, hair, asset, scene)
        actor.timer = random.nextFloat() * 3f
        return actor
    }

    fun update(delta: Float, player: Vector3) {
        val dt = delta.coerceIn(0f, .05f)
        playerDamageCooldown = max(0f, playerDamageCooldown - dt)
        actors.forEach { actor ->
            actor.timer -= dt
            actor.attackCooldown = max(0f, actor.attackCooldown - dt)
            val def = actor.definition
            val dx = player.x - actor.position.x
            val dz = player.z - actor.position.z
            val distance2 = dx * dx + dz * dz

            when (def.disposition) {
                Disposition.HOSTILE -> {
                    if (distance2 < 18f * 18f) actor.state = State.CHASE
                    else if (distance2 > 24f * 24f) actor.state = State.RETURN
                }
                Disposition.FRIENDLY -> {
                    actor.state = if (actor.hasMetPlayer && distance2 > 4f && distance2 < 11f * 11f)
                        State.FOLLOW else if (actor.position.dst2(actor.target) < .8f && actor.timer <= 0f)
                        State.IDLE else actor.state
                }
                Disposition.NEUTRAL -> {
                    if (actor.position.dst2(actor.target) < .8f && actor.timer <= 0f) actor.state = State.IDLE
                }
            }

            when (actor.state) {
                State.IDLE -> if (actor.timer <= 0f) {
                    actor.target.set(
                        def.home.x + (random.nextFloat() - .5f) * 2.8f,
                        0f,
                        def.home.z + (random.nextFloat() - .5f) * 2.8f
                    )
                    actor.timer = 1.5f + random.nextFloat() * 3.5f
                    actor.state = State.WANDER
                }
                State.WANDER, State.RETURN, State.FOLLOW, State.CHASE -> {
                    val target = when (actor.state) {
                        State.RETURN -> def.home
                        State.FOLLOW -> Vector3(player.x - dx / max(1f, sqrt(distance2)) * 2.6f, 0f,
                            player.z - dz / max(1f, sqrt(distance2)) * 2.6f)
                        State.CHASE -> player
                        else -> actor.target
                    }
                    val vx = target.x - actor.position.x
                    val vz = target.z - actor.position.z
                    val dist = sqrt(vx * vx + vz * vz)
                    if (dist > .18f) {
                        val speed = when (actor.state) {
                            State.CHASE -> 2.25f
                            State.FOLLOW -> 2.0f
                            State.RETURN -> 1.65f
                            else -> .65f
                        }
                        val step = min(dist, speed * dt)
                        val nx = actor.position.x + vx / dist * step
                        val nz = actor.position.z + vz / dist * step
                        if (!blocked(nx, actor.position.z, .32f)) actor.position.x = nx
                        if (!blocked(actor.position.x, nz, .32f)) actor.position.z = nz
                    } else if (actor.state == State.WANDER || actor.state == State.RETURN) {
                        actor.state = State.IDLE
                        actor.timer = .8f + random.nextFloat() * 2.5f
                    }
                }
            }

            if (def.disposition == Disposition.HOSTILE && distance2 < 2.7f * 2.7f &&
                actor.attackCooldown <= 0f && playerDamageCooldown <= 0f) {
                actor.attackCooldown = 1.6f
                playerDamageCooldown = .55f
                onPlayerHit(6f)
            }

            actor.scene?.let { loaded ->
                loaded.modelInstance.transform.setTranslation(actor.position)
                loaded.animationController?.update(dt)
            }
            actor.body?.transform?.setToTranslation(actor.position.x, .76f, actor.position.z)
            actor.head?.transform?.setToTranslation(actor.position.x, 1.38f, actor.position.z)
            actor.hair?.transform?.setToTranslation(actor.position.x, 1.58f, actor.position.z)
        }
    }

    fun render(batch: ModelBatch, environment: Environment) {
        actors.forEach { actor ->
            actor.scene?.let { batch.render(it, environment) }
            actor.body?.let { batch.render(it, environment) }
            actor.head?.let { batch.render(it, environment) }
            actor.hair?.let { batch.render(it, environment) }
        }
    }

    fun nearestPrompt(player: Vector3, maxDistance: Float = 5.2f): String? {
        val actor = actors.minByOrNull { it.position.dst2(player) } ?: return null
        if (actor.position.dst2(player) > maxDistance * maxDistance) return null
        return actor.definition.name + " · " + actor.definition.role
    }

    fun talkNearest(player: Vector3, maxDistance: Float = 3.8f): Pair<String, String>? {
        val actor = actors.minByOrNull { it.position.dst2(player) } ?: return null
        if (actor.position.dst2(player) > maxDistance * maxDistance) return null
        actor.hasMetPlayer = true
        val line = actor.definition.lines[actor.dialogueIndex % actor.definition.lines.size]
        actor.dialogueIndex++
        val prefix = when (actor.definition.disposition) {
            Disposition.HOSTILE -> " • hostile"
            Disposition.NEUTRAL -> " • neutral"
            Disposition.FRIENDLY -> " • friendly"
        }
        return actor.definition.name + prefix to line
    }

    fun dispose() {
        actors.forEach { it.asset?.dispose() }
        appearances.values.forEach {
            it.body.dispose()
            it.head.dispose()
            it.hair.dispose()
        }
        actors.clear()
        appearances.clear()
    }
}
