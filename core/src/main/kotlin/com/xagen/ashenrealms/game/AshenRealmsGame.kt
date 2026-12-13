package com.xagen.ashenrealms.game

import com.badlogic.gdx.ApplicationAdapter
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.InputAdapter
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.maps.objects.RectangleMapObject
import com.badlogic.gdx.maps.tiled.TmxMapLoader
import com.badlogic.gdx.maps.tiled.TiledMap
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer
import com.badlogic.gdx.math.Rectangle
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.utils.Pool
import com.badlogic.gdx.utils.ScreenUtils
import com.badlogic.gdx.utils.JsonReader
import kotlin.math.min
import kotlin.math.max
import kotlin.random.Random
import com.xagen.ashenrealms.game.items.*
import com.badlogic.gdx.math.Vector3

private enum class EnemyKind { MELEE, RANGED, FAST }
private enum class AiState { PATROL, CHASE, ATTACK }
private enum class ActorState { IDLE, RUN, ATTACK, DEAD }

private data class EnemyStats(val hp: Float, val speed: Float, val damage: Float, val range: Float, val cooldown: Float)
private data class Balance(
    val hp: Float = 100f, val maxRage: Float = 100f, val attack: Float = 18f,
    val attackRange: Float = 1.45f, val attackCooldown: Float = .42f,
    val areaDamage: Float = 34f, val areaRadius: Float = 2.4f,
    val dashDistance: Float = 3.2f, val dashCooldown: Float = 4.5f,
    val rageCost: Float = 25f, val enemies: Map<EnemyKind, EnemyStats> = emptyMap(), val potionCooldown:Float=12f, val potionHealFraction:Float=.35f
) {
    companion object {
        fun load(): Balance = try {
            val root = JsonReader().parse(Gdx.files.internal("data/balance.json"))
            fun n(parent: String, key: String, fallback: Float) = root.get(parent)?.getFloat(key, fallback) ?: fallback
            val defaults = mapOf(
                EnemyKind.MELEE to EnemyStats(42f,1.45f,7f,1.1f,1.15f),
                EnemyKind.RANGED to EnemyStats(30f,1f,6f,5.2f,1.8f),
                EnemyKind.FAST to EnemyStats(25f,2.5f,5f,.95f,.85f)
            )
            val nodes = root.get("enemies")
            val stats = defaults.mapValues { (kind, d) ->
                val key = when(kind) { EnemyKind.MELEE -> "melee"; EnemyKind.RANGED -> "ranged"; EnemyKind.FAST -> "fast" }
                val v = nodes?.get(key)
                if (v == null) d else EnemyStats(v.getFloat("hp",d.hp),v.getFloat("speed",d.speed),v.getFloat("damage",d.damage),v.getFloat("range",d.range),v.getFloat("cooldown",d.cooldown))
            }
            Balance(n("player","hp",100f),n("player","maxRage",100f),n("combat","attackDamage",18f),
                n("combat","attackRange",1.45f),n("combat","attackCooldown",.42f),
                n("skills","areaDamage",34f),n("skills","areaRadius",2.4f),
                n("skills","dashDistance",3.2f),n("skills","dashCooldown",4.5f),n("skills","rageCost",25f),stats,n("potions","cooldown",12f),n("potions","healFraction",.35f))
        } catch (_: Exception) {
            Balance(enemies = mapOf(
                EnemyKind.MELEE to EnemyStats(42f,1.45f,7f,1.1f,1.15f),
                EnemyKind.RANGED to EnemyStats(30f,1f,6f,5.2f,1.8f),
                EnemyKind.FAST to EnemyStats(25f,2.5f,5f,.95f,.85f)))
        }
    }
}

private class Enemy : Pool.Poolable {
    val pos = Vector2(); val velocity = Vector2()
    var kind = EnemyKind.MELEE; var hp = 40f; var maxHp = 40f
    var speed = 1f; var damage = 5f; var range = 1f; var cooldown = 1f
    var attackTimer = 0f; var patrolAngle = 0f; var state = AiState.PATROL; var alive = true; var elite = false
    fun init(x:Float,y:Float,k:EnemyKind,s:EnemyStats) {
        pos.set(x,y); velocity.setZero(); kind=k; hp=s.hp; maxHp=s.hp; speed=s.speed
        damage=s.damage; range=s.range; cooldown=s.cooldown; attackTimer=0f; patrolAngle=0f; state=AiState.PATROL; alive=true; elite=false
    }
    override fun reset() { pos.setZero(); velocity.setZero(); alive=false; elite=false }
}
private class DamageNumber : Pool.Poolable {
    val pos = Vector2(); var value=0; var life=.8f; var critical=false
    fun init(x:Float,y:Float,v:Int,c:Boolean) { pos.set(x,y); value=v; critical=c; life=.8f }
    override fun reset() { pos.setZero(); value=0; life=.8f; critical=false }
}
private class Player {
    val pos=Vector2(40f,28f); val velocity=Vector2()
    var hp=100f; var maxHp=100f; var rage=0f; var maxRage=100f
    var attackTimer=0f; var invulnerable=0f; var state=ActorState.IDLE
}
private class World {
    val player=Player()
    val enemies=Array<Enemy>(); val numbers=Array<DamageNumber>(); val walls=Array<Rectangle>()
    val enemyPool=object:Pool<Enemy>(24,80) { override fun newObject()=Enemy() }
    val numberPool=object:Pool<DamageNumber>(32,128) { override fun newObject()=DamageNumber() }
    var width=120f; var height=84f; var paused=false; var dead=false
    fun reset() {
        enemies.forEach { enemyPool.free(it) }; enemies.clear()
        numbers.forEach { numberPool.free(it) }; numbers.clear()
        player.pos.set(60f,42f); player.velocity.setZero(); player.hp=player.maxHp
        player.rage=0f; player.attackTimer=0f; player.invulnerable=0f; player.state=ActorState.IDLE
        paused=false; dead=false
    }
}

private class Controls : InputAdapter() {
    val move=Vector2()
    var attack=false; var area=false; var dash=false; var pause=false; var inventoryToggle=false; var potionUse=false; var townToggle=false
    var uiMode=false; var uiReleased=false; var uiStartX=0f; var uiStartY=0f; var uiEndX=0f; var uiEndY=0f
    private var uiPointer=-1
    private var stick=-1; private var button=-1
    private var origin=Vector2(); private var radius=90f; private var w=720f; private var h=1280f
    fun resize(width:Int,height:Int) { w=width.toFloat(); h=height.toFloat(); radius=height*.075f }
    override fun keyDown(k:Int):Boolean {
        if(k==Input.Keys.SPACE) attack=true
        if(k==Input.Keys.Q) area=true
        if(k==Input.Keys.E) dash=true
        if(k==Input.Keys.ESCAPE) pause=true
        if(k==Input.Keys.I) inventoryToggle=true
        if(k==Input.Keys.H) potionUse=true
        if(k==Input.Keys.T) townToggle=true
        return false
    }
    override fun keyUp(k:Int):Boolean {
        if(k==Input.Keys.SPACE) attack=false
        if(k==Input.Keys.Q) area=false
        if(k==Input.Keys.E) dash=false
        return false
    }
    override fun touchDown(x:Int,y:Int,p:Int,b:Int):Boolean {
        val sy=h-y
        if(sy>h*.90f) {
            when { x>w*.86f -> pause=true; x>w*.69f -> inventoryToggle=true; x>w*.51f -> potionUse=true; x>w*.33f -> townToggle=true }
            return true
        }
        if(uiMode) { uiPointer=p; uiStartX=x.toFloat(); uiStartY=sy; uiEndX=uiStartX; uiEndY=uiStartY; return true }
        if(x<w*.48f && sy<h*.48f && stick==-1) { stick=p; origin.set(x.toFloat(),sy); updateStick(x.toFloat(),sy); return true }
        if(x>w*.5f && button==-1) {
            button=p
            when { x>w*.80f && sy<h*.28f -> attack=true; x>w*.68f && sy<h*.45f -> area=true; x>w*.5f && sy<h*.45f -> dash=true }
            return true
        }
        return false
    }
    override fun touchDragged(x:Int,y:Int,p:Int):Boolean { if(p==uiPointer) { uiEndX=x.toFloat(); uiEndY=h-y; return true }; if(p==stick) { updateStick(x.toFloat(),h-y); return true }; return false }
    override fun touchUp(x:Int,y:Int,p:Int,b:Int):Boolean {
        if(p==uiPointer) { uiEndX=x.toFloat(); uiEndY=h-y; uiReleased=true; uiPointer=-1; return true }
        if(p==stick) { stick=-1; move.setZero(); return true }
        if(p==button) { button=-1; attack=false; area=false; dash=false; return true }
        return false
    }
    private fun updateStick(x:Float,y:Float) { move.set(x-origin.x,y-origin.y); if(move.len()>radius) move.setLength(radius); move.scl(1f/radius) }
    fun vector():Vector2 {
        val x=(if(Gdx.input.isKeyPressed(Input.Keys.D)||Gdx.input.isKeyPressed(Input.Keys.RIGHT)) 1f else 0f)-
            (if(Gdx.input.isKeyPressed(Input.Keys.A)||Gdx.input.isKeyPressed(Input.Keys.LEFT)) 1f else 0f)
        val y=(if(Gdx.input.isKeyPressed(Input.Keys.W)||Gdx.input.isKeyPressed(Input.Keys.UP)) 1f else 0f)-
            (if(Gdx.input.isKeyPressed(Input.Keys.S)||Gdx.input.isKeyPressed(Input.Keys.DOWN)) 1f else 0f)
        return if(x!=0f||y!=0f) Vector2(x,y).nor() else move.cpy()
    }
}

class AshenRealmsGame : ApplicationAdapter() {
    private lateinit var world:World; private lateinit var balance:Balance
    private lateinit var controls:Controls; private lateinit var camera:OrthographicCamera
    private lateinit var shapes:ShapeRenderer; private lateinit var batch:SpriteBatch
    private var forestAtlas:Texture?=null
    private var forestCells:kotlin.Array<kotlin.Array<TextureRegion>>?=null
    private lateinit var font:BitmapFont
    private var warriorTexture:Texture?=null
    private var skeletonTexture:Texture?=null
    private val forestTrees=mutableListOf<Vector2>()
    private val forestRocks=mutableListOf<Vector2>()
    private val enemyTextures=mutableMapOf<EnemyKind,Texture>()
    private var tiledMap:TiledMap?=null
    private var mapRenderer:OrthogonalTiledMapRenderer?=null
    private var areaCd=0f; private var dashCd=0f; private val dashDir=Vector2(1f,0f)
    private var attackEffectTimer=0f; private var attackAngle=0f
    private lateinit var itemGenerator:ItemGenerator
    private lateinit var lootSystem:LootSystem
    private val inventory=InventoryGrid(10,6)
    private val equipment=Equipment()
    private lateinit var potionSystem:PotionSystem
    private val baseStats=HeroBaseStats()
    private var heroStats=StatsCalculator.calculate(baseStats,equipment)
    private var gold=0
    private var inventoryOpen=false
    private var selectedItemId:Long?=null
    private lateinit var merchant:Merchant
    private lateinit var blacksmith:Blacksmith
    private var townOpen=false
    private var townPanel=TownPanel.HUB
    private var selectedShopItemId:Long?=null
    private var selectedSmithItemId:Long?=null
    private var hitCounter=0
    private val chestPosition=Vector2(65f,45f)
    private var chestOpened=false
    private var hideWhiteLoot=false
    private var hideBlueLoot=false
    private var areaButton=Vector2(); private var dashButton=Vector2(); private var attackButton=Vector2()
    override fun create() {
        balance=Balance.load(); world=World()
        val itemConfig=ItemDataLoader.load()
        itemGenerator=ItemGenerator(itemConfig,20261213L)
        lootSystem=LootSystem(itemGenerator,20261214L)
        merchant=Merchant(itemGenerator,itemConfig.merchantStockCount)
        blacksmith=Blacksmith(itemConfig.upgradeCostPerLevel,itemConfig.reforgeCostPerLevel,itemConfig.maxUpgradeLevel)
        potionSystem=PotionSystem(balance.potionCooldown,balance.potionHealFraction)
        heroStats=StatsCalculator.calculate(baseStats,equipment)
        world.player.hp=balance.hp; world.player.maxHp=balance.hp; world.player.maxRage=balance.maxRage
        loadForestDecor(); loadTiledCollision(); spawnEnemies()
        controls=Controls(); Gdx.input.inputProcessor=controls
        camera=OrthographicCamera(20f,20f*Gdx.graphics.height/Gdx.graphics.width)
        camera.position.set(world.player.pos.x,world.player.pos.y,0f)
        shapes=ShapeRenderer(); batch=SpriteBatch(); loadForestAtlas(); font=try { BitmapFont(Gdx.files.internal("fonts/russian.fnt")) } catch (_:Exception) { BitmapFont() }
        loadCharacterSprites()
        resize(Gdx.graphics.width,Gdx.graphics.height)
    }
    private fun loadForestAtlas() {
        forestAtlas=try {
            Texture(Gdx.files.internal("forest_atlas.png")).also {
                it.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear)
            }
        } catch (_:Exception) { null }
        val texture=forestAtlas ?: return
        val cellW=texture.width/4
        val cellH=texture.height/4
        forestCells=kotlin.Array(4) { row ->
            kotlin.Array(4) { col ->
                val w=if(col==3) texture.width-col*cellW else cellW
                val h=if(row==3) texture.height-row*cellH else cellH
                TextureRegion(texture,col*cellW,row*cellH,w,h)
            }
        }
    }
    private fun loadCharacterSprites() {
        fun load(path:String):Texture? = try { Texture(Gdx.files.internal(path)).also { it.setFilter(Texture.TextureFilter.Linear,Texture.TextureFilter.Linear) } } catch (_:Exception) { null }
        warriorTexture=load("sprites/warrior.png")
        skeletonTexture=load("sprites/skeleton.png")
        load("sprites/orc.png")?.let { enemyTextures[EnemyKind.MELEE]=it }
        load("sprites/necromancer.png")?.let { enemyTextures[EnemyKind.RANGED]=it }
        load("sprites/wolf.png")?.let { enemyTextures[EnemyKind.FAST]=it }
    }
    private fun loadTiledCollision() {
        try {
            val map=TmxMapLoader().load("maps/ashen_grove.tmx")
            map.layers.get("collision")?.objects?.forEach { obj ->
                if(obj is RectangleMapObject) {
                    val r=obj.rectangle
                    world.walls.add(Rectangle(r.x/16f,(896f-r.y-r.height)/16f,r.width/16f,r.height/16f))
                }
            }
            map.dispose()
        } catch(_:Exception) {
            world.walls.add(Rectangle(16f,16f,2f,6f)); world.walls.add(Rectangle(44f,30f,7f,1.2f))
        }
    }
    private fun spawnEnemies() {
        val placements=listOf(
            Triple(EnemyKind.MELEE,24f,22f),Triple(EnemyKind.MELEE,53f,36f),Triple(EnemyKind.MELEE,65f,17f),
            Triple(EnemyKind.RANGED,18f,42f),Triple(EnemyKind.RANGED,61f,47f),Triple(EnemyKind.RANGED,31f,12f),
            Triple(EnemyKind.FAST,28f,47f),Triple(EnemyKind.FAST,56f,24f),Triple(EnemyKind.FAST,12f,19f),
            Triple(EnemyKind.MELEE,43f,9f),Triple(EnemyKind.RANGED,72f,31f),Triple(EnemyKind.FAST,70f,9f),
            Triple(EnemyKind.MELEE,91f,23f),Triple(EnemyKind.RANGED,103f,58f),Triple(EnemyKind.FAST,86f,70f),
            Triple(EnemyKind.MELEE,16f,72f),Triple(EnemyKind.RANGED,48f,76f),Triple(EnemyKind.FAST,112f,37f),
            Triple(EnemyKind.MELEE,94f,45f),Triple(EnemyKind.RANGED,78f,12f),Triple(EnemyKind.FAST,35f,62f),
            Triple(EnemyKind.MELEE,109f,77f),Triple(EnemyKind.RANGED,14f,55f),Triple(EnemyKind.FAST,65f,78f)
        )
        placements.forEachIndexed { index, (kind,x,y) ->
            val stats=balance.enemies[kind] ?: EnemyStats(35f,1.4f,6f,1.2f,1.2f)
            world.enemyPool.obtain().also {
                val elite=index==11
                it.init(x,y,kind,if(elite) stats.copy(hp=stats.hp*2.5f,damage=stats.damage*1.35f) else stats)
                it.elite=elite
                world.enemies.add(it)
            }
        }
    }
    override fun render() {
        val dt=min(Gdx.graphics.deltaTime,1f/30f)
        if(controls.pause) { world.paused=!world.paused; controls.pause=false }
        if(world.dead && (Gdx.input.justTouched()||controls.attack)) { world.reset(); areaCd=0f; dashCd=0f; chestOpened=false; lootSystem.clear(); spawnEnemies() }
        controls.uiMode=inventoryOpen||townOpen
        if(controls.inventoryToggle) { inventoryOpen=!inventoryOpen; townOpen=false; controls.inventoryToggle=false }
        if(controls.townToggle) {
            townOpen=!townOpen; inventoryOpen=false; controls.townToggle=false
            if(townOpen) { townPanel=TownPanel.HUB; merchant.refresh(1) }
        }
        if(!world.paused&&!world.dead&&!inventoryOpen&&!townOpen) update(dt)
        if(inventoryOpen && Gdx.input.justTouched()) processInventoryTap()
        if(inventoryOpen && controls.uiReleased) processInventoryDrag()
        if(townOpen && Gdx.input.justTouched()) processTownTap()
        ScreenUtils.clear(.035f,.055f,.045f,1f)
        camera.update(); drawWorld()
        drawHud()
        if(inventoryOpen) drawInventoryOverlay()
        if(townOpen) drawTownOverlay()
        if(world.paused||world.dead) drawOverlay()
    }
    private fun update(dt:Float) {
        val p=world.player
        p.attackTimer=(p.attackTimer-dt).coerceAtLeast(0f); p.invulnerable=(p.invulnerable-dt).coerceAtLeast(0f)
        lootSystem.update(dt); potionSystem.update(dt)
        if(controls.potionUse) { p.hp=potionSystem.use(p.hp,p.maxHp); controls.potionUse=false }
        val nearbyGold=lootSystem.drops.filter { it.gold>0 && it.position.dst2(p.pos)<=1.35f*1.35f }
        nearbyGold.forEach { d -> gold+=d.gold; lootSystem.drops.removeValue(d,true); lootSystem.release(d) }
        if(Gdx.input.justTouched()) tryPickupAtScreen(Gdx.input.x,Gdx.input.y)
        attackEffectTimer=(attackEffectTimer-dt).coerceAtLeast(0f)
        areaCd=(areaCd-dt).coerceAtLeast(0f); dashCd=(dashCd-dt).coerceAtLeast(0f)
        val dir=controls.vector()
        p.velocity.set(dir).scl(4.2f)
        val next=p.pos.cpy().mulAdd(p.velocity,dt).also {
            it.x=it.x.coerceIn(.55f,world.width-.55f); it.y=it.y.coerceIn(.55f,world.height-.55f)
        }
        if(world.walls.none { it.contains(next) }) p.pos.set(next)
        p.state=if(dir.isZero(.05f)) ActorState.IDLE else ActorState.RUN
        if(dir.len2()>.01f) dashDir.set(dir)
        if(controls.attack) basicAttack()
        if(controls.area) { if(areaCd<=0f&&areaStrike()) areaCd=6f; controls.area=false }
        if(controls.dash) { if(dashCd<=0f&&dash()) dashCd=balance.dashCooldown; controls.dash=false }
        updateAi(dt); updateNumbers(dt)
        camera.position.x+=(p.pos.x-camera.position.x)*min(1f,dt*6f)
        camera.position.y+=(p.pos.y-camera.position.y)*min(1f,dt*6f)
        // If the visible camera area is larger than the map (common on portrait phones),
        // keep the camera centered instead of calling coerceIn() with an inverted range.
        val halfW = camera.viewportWidth / 2f
        val halfH = camera.viewportHeight / 2f
        camera.position.x = if (camera.viewportWidth >= world.width) world.width / 2f
            else camera.position.x.coerceIn(halfW, world.width - halfW)
        camera.position.y = if (camera.viewportHeight >= world.height) world.height / 2f
            else camera.position.y.coerceIn(halfH, world.height - halfH)
    }
    private fun basicAttack() {
        val p=world.player
        if(p.attackTimer>0f) return
        p.attackTimer=balance.attackCooldown/heroStats.attackSpeed.coerceAtLeast(.25f); p.state=ActorState.ATTACK
        attackEffectTimer=.20f
        val target=world.enemies.filter { it.alive&&it.pos.dst2(p.pos)<=balance.attackRange*balance.attackRange }
            .minByOrNull { it.pos.dst2(p.pos) }
        if(target!=null) {
            attackAngle=target.pos.cpy().sub(p.pos).angleDeg()
            hit(target,heroStats.damage,heroStats.critChance)
        } else attackAngle=if(dashDir.isZero(.01f)) 0f else dashDir.angleDeg()
        p.rage=(p.rage+8f).coerceAtMost(p.maxRage)
    }
    private fun areaStrike():Boolean {
        val p=world.player
        if(p.rage<balance.rageCost) return false
        p.rage-=balance.rageCost
        val targets=world.enemies.filter { it.alive&&it.pos.dst2(p.pos)<=balance.areaRadius*balance.areaRadius }
        targets.forEach { hit(it,heroStats.damage*1.65f,heroStats.critChance) }
        if(equipment.all().values.any { it.legendaryEffect==UniqueEffect.WHIRLWIND_ECHO }) targets.filter { it.alive }.forEach { hit(it,heroStats.damage*.65f,heroStats.critChance) }
        p.state=ActorState.ATTACK
        return true
    }
    private fun dash():Boolean {
        val p=world.player
        if(p.rage<balance.rageCost) return false
        p.rage-=balance.rageCost
        val dest=p.pos.cpy().mulAdd(dashDir.nor(),balance.dashDistance)
        dest.x=dest.x.coerceIn(.6f,world.width-.6f); dest.y=dest.y.coerceIn(.6f,world.height-.6f)
        if(world.walls.none { it.contains(dest) }) p.pos.set(dest)
        p.invulnerable=.28f
        world.enemies.filter { it.alive&&it.pos.dst2(p.pos)<1.6f }.forEach { hit(it,heroStats.damage*(if(equipment.all().values.any { item->item.legendaryEffect==UniqueEffect.DASH_BURN }) 1.3f else .8f),heroStats.critChance) }
        return true
    }
    private fun hit(e:Enemy,base:Float,critChance:Float) {
        if(!e.alive) return
        val crit=Random.nextFloat()<critChance
        val effects=equipment.all().values.map { it.legendaryEffect }.toSet()
        hitCounter++
        var damage=base*(if(crit) 1.8f else 1f)
        if(UniqueEffect.CRITICAL_BLEED in effects && crit) damage*=1.25f
        if(UniqueEffect.LIGHTNING_EVERY_FIFTH_HIT in effects && hitCounter%5==0) damage+=base*.8f
        e.hp=max(0f,e.hp-damage); number(e.pos.x,e.pos.y+.7f,damage.toInt(),crit)
        if(UniqueEffect.LIGHTNING_EVERY_FIFTH_HIT in effects && hitCounter%5==0) number(e.pos.x,e.pos.y+1.15f,(base*.8f).toInt(),true)
        world.player.rage=(world.player.rage+(if(crit) 7f else 4f)+(if(UniqueEffect.RAGE_ON_HIT in effects) 4f else 0f)).coerceAtMost(world.player.maxRage)
        world.player.hp=(world.player.hp+heroStats.lifeOnHit).coerceAtMost(world.player.maxHp)
        if(e.hp<=0f) {
            lootSystem.drop(if(e.elite) LootSource.ELITE else LootSource.NORMAL_ENEMY,e.pos.x,e.pos.y,1)
            if(e.elite && UniqueEffect.HEAL_ON_ELITE_KILL in effects) world.player.hp=(world.player.hp+world.player.maxHp*.25f).coerceAtMost(world.player.maxHp)
            e.alive=false; world.enemyPool.free(e)
        }
    }
    private fun damagePlayer(damage:Float) {
        val p=world.player
        if(p.invulnerable>0f||p.hp<=0f) return
        val reduced=damage*100f/(100f+heroStats.armor.coerceAtLeast(0f))
        p.hp=max(0f,p.hp-reduced); p.invulnerable=.4f
        number(p.pos.x,p.pos.y+.8f,reduced.toInt(),false)
        if(p.hp<=0f) { p.state=ActorState.DEAD; world.dead=true }
    }
    private fun updateAi(dt:Float) {
        val player=world.player.pos
        val iterator=world.enemies.iterator()
        while(iterator.hasNext()) {
            val e=iterator.next()
            if(!e.alive) { iterator.remove(); continue }
            e.attackTimer=(e.attackTimer-dt).coerceAtLeast(0f)
            val distance=e.pos.dst(player)
            e.state=when { distance<=e.range -> AiState.ATTACK; distance<if(e.kind==EnemyKind.RANGED) 8.5f else 7f -> AiState.CHASE; else -> AiState.PATROL }
            when(e.state) {
                AiState.PATROL -> { e.patrolAngle+=dt*.55f; e.velocity.set(kotlin.math.cos(e.patrolAngle),kotlin.math.sin(e.patrolAngle)).scl(e.speed*.22f) }
                AiState.CHASE -> e.velocity.set(player).sub(e.pos).nor().scl(e.speed)
                AiState.ATTACK -> {
                    e.velocity.setZero()
                    if(e.attackTimer<=0f) { e.attackTimer=e.cooldown; damagePlayer(e.damage) }
                }
            }
            if(e.state!=AiState.ATTACK) {
                val dest=e.pos.cpy().mulAdd(e.velocity,dt)
                if(world.walls.none { it.contains(dest) }) e.pos.set(dest)
            }
        }
    }
    private fun number(x:Float,y:Float,value:Int,critical:Boolean) {
        world.numberPool.obtain().also { it.init(x,y,value,critical); world.numbers.add(it) }
    }
    private fun updateNumbers(dt:Float) {
        val it=world.numbers.iterator()
        while(it.hasNext()) { val n=it.next(); n.life-=dt; n.pos.y+=dt*.8f; if(n.life<=0f) { world.numberPool.free(n); it.remove() } }
    }

    private fun loadForestDecor() {
        val random=Random(731942)
        repeat(72) {
            val x=random.nextFloat()*world.width
            val y=random.nextFloat()*world.height
            if(Vector2(x,y).dst(60f,42f)>9f) forestTrees.add(Vector2(x,y))
        }
        repeat(105) {
            val x=random.nextFloat()*world.width
            val y=random.nextFloat()*world.height
            if(Vector2(x,y).dst(60f,42f)>6f) forestRocks.add(Vector2(x,y))
        }
    }
    private fun drawForestDecor() {
        forestRocks.forEachIndexed { i,p ->
            shapes.color=Color(.035f,.055f,.035f,.8f)
            shapes.ellipse(p.x-.48f,p.y-.18f,.96f,.38f)
            shapes.color=if(i%3==0) Color(.34f,.36f,.31f,1f) else Color(.25f,.30f,.25f,1f)
            shapes.circle(p.x,p.y,.24f+(i%3)*.035f)
            shapes.color=Color(.43f,.46f,.39f,1f)
            shapes.circle(p.x-.07f,p.y+.08f,.10f)
        }
        forestTrees.forEachIndexed { i,p ->
            val size=.62f+(i%4)*.11f
            shapes.color=Color(.035f,.06f,.035f,.8f)
            shapes.ellipse(p.x-size,p.y-size*.30f,size*2f,size*.65f)
            shapes.color=Color(.25f,.15f,.085f,1f)
            shapes.rect(p.x-.12f,p.y-.18f,.24f,.76f)
            shapes.color=Color(.34f,.22f,.12f,1f); shapes.rect(p.x-.27f,p.y-.12f,.54f,.10f)
            shapes.color=when(i%4) {
                0 -> Color(.075f,.25f,.095f,1f)
                1 -> Color(.10f,.31f,.12f,1f)
                2 -> Color(.14f,.34f,.13f,1f)
                else -> Color(.08f,.22f,.09f,1f)
            }
            shapes.circle(p.x,p.y+.48f,size)
            shapes.circle(p.x-size*.48f,p.y+.37f,size*.68f)
            shapes.circle(p.x+size*.48f,p.y+.39f,size*.68f)
            shapes.circle(p.x,p.y+.80f,size*.64f)
            shapes.color=Color(.24f,.43f,.18f,1f)
            shapes.circle(p.x-.12f,p.y+.62f,size*.34f)
            shapes.color=Color(.36f,.53f,.22f,1f); shapes.circle(p.x+size*.28f,p.y+.68f,size*.18f)
            shapes.color=Color(.06f,.17f,.07f,.65f); shapes.circle(p.x-size*.28f,p.y+.18f,size*.28f)
        }
    }

    private fun drawForestAtlasGround():Boolean {
        val cells=forestCells ?: return false
        batch.projectionMatrix=camera.combined
        batch.color=Color.WHITE
        batch.begin()
        // Use only the lush green grass tile. The other cells in this atlas
        // are autumn leaves and a dirt path, not interchangeable grass variants.
        // Slight overlap hides transparent margins so the dark base cannot show
        // through as large gaps between patches.
        var y=0f
        while(y<world.height) {
            var x=0f
            while(x<world.width) {
                batch.draw(cells[0][0],x,y,8.6f,8.6f)
                x+=8f
            }
            y+=8f
        }
        batch.end()
        return true
    }

    private fun drawForestAtlasObjects() {
        val cells=forestCells ?: return
        batch.projectionMatrix=camera.combined
        batch.color=Color.WHITE
        batch.begin()
        forestTrees.forEachIndexed { i,p ->
            val size=2.8f+(i%3)*.55f
            batch.draw(cells[1][i%4],p.x-size*.5f,p.y-size*.28f,size,size*1.35f)
        }
        forestRocks.forEachIndexed { i,p ->
            val size=1.35f+(i%3)*.28f
            batch.draw(cells[2][i%4],p.x-size*.5f,p.y-size*.38f,size,size)
        }
        for(i in 0 until 5) {
            val x=12f+(i*23f)%95f
            val y=10f+(i*17f)%62f
            batch.draw(cells[3][i%4],x,y,4.2f,4.2f)
        }
        batch.end()
    }

    private fun drawWorld() {
        shapes.projectionMatrix=camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.16f,.29f,.12f,1f); shapes.rect(0f,0f,world.width,world.height)
        shapes.end()
        val atlasReady=drawForestAtlasGround()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        if(!atlasReady) {
            for(x in 0 until world.width.toInt()) for(y in 0 until world.height.toInt()) if((x+y)%2==0) {
                shapes.color=Color(.12f,.22f,.13f,1f); shapes.rect(x.toFloat(),y.toFloat(),.98f,.98f)
            }
            for(i in 0 until 980) {
                val x=((i*37)%1197)/10f+.3f; val y=((i*61)%837)/10f+.3f
                shapes.color=if(i%3==0) Color(.24f,.34f,.17f,1f) else Color(.17f,.29f,.14f,1f)
                shapes.circle(x,y,if(i%5==0) .14f else .09f)
                if(i%11==0) { shapes.color=Color(.72f,.62f,.34f,1f); shapes.circle(x+.10f,y+.08f,.045f) }
            }
            drawForestDecor()
        }
        world.walls.forEach { r ->
            shapes.color=Color(.24f,.18f,.12f,1f); shapes.rect(r.x,r.y,r.width,r.height)
            shapes.color=Color(.36f,.28f,.18f,1f); shapes.rect(r.x,r.y+r.height-.12f,r.width,.12f)
        }
        world.enemies.forEach { if(it.alive) { shapes.color=Color(.04f,.04f,.04f,.72f); shapes.ellipse(it.pos.x-.42f,it.pos.y-.20f,.84f,.30f) } }
        shapes.color=Color(.04f,.04f,.04f,.78f); shapes.ellipse(world.player.pos.x-.43f,world.player.pos.y-.20f,.86f,.32f)
        shapes.color=if(chestOpened) Color(.22f,.16f,.10f,1f) else Color(.48f,.30f,.12f,1f)
        shapes.rect(chestPosition.x-.48f,chestPosition.y-.30f,.96f,.60f)
        shapes.color=Color.GOLD; shapes.rect(chestPosition.x-.06f,chestPosition.y-.08f,.12f,.18f)
        shapes.end()
        if(atlasReady) drawForestAtlasObjects()
        drawActorSprites()
        if(attackEffectTimer>0f) drawAttackEffect()
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        world.enemies.filter { it.alive }.forEach { e ->
            shapes.color=Color(.08f,.02f,.02f,1f); shapes.rect(e.pos.x-.42f,e.pos.y+.62f,.84f,.10f)
            shapes.color=Color(.78f,.12f,.10f,1f); shapes.rect(e.pos.x-.42f,e.pos.y+.62f,.84f*(e.hp/e.maxHp).coerceIn(0f,1f),.10f)
        }
        shapes.end()
        drawLootDrops()
        batch.projectionMatrix=camera.combined; batch.begin()
        world.numbers.forEach { n ->
            font.color=if(n.critical) Color.GOLD else Color.WHITE
            font.data.setScale(if(n.critical) .38f else .30f)
            font.draw(batch,if(n.critical) "${n.value}!" else n.value.toString(),n.pos.x,n.pos.y)
        }
        font.color=Color.WHITE; font.data.setScale(1f); batch.end()
    }

    private fun drawLootDrops() {
        shapes.projectionMatrix=camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        lootSystem.drops.filter { d -> !(hideWhiteLoot && d.item?.rarity==Rarity.NORMAL) && !(hideBlueLoot && d.item?.rarity==Rarity.MAGIC) }.forEach { d ->
            val fall=(.55f-d.life*1.8f).coerceAtLeast(0f)
            val color=when(d.item?.rarity) {
                Rarity.MAGIC -> Color(0.25f,0.52f,1f,1f)
                Rarity.RARE -> Color.GOLD
                Rarity.LEGENDARY -> Color.ORANGE
                else -> if(d.potion) Color.GREEN else Color.LIGHT_GRAY
            }
            shapes.color=Color(.02f,.02f,.02f,.65f)
            shapes.ellipse(d.position.x-.34f,d.position.y-.18f,.68f,.24f)
            shapes.color=color
            shapes.rect(d.position.x-.055f,d.position.y+.10f+fall,.11f,.85f)
            shapes.circle(d.position.x,d.position.y+.94f+fall+kotlin.math.sin(d.bobPhase)*.07f,.13f)
        }
        shapes.end()
        batch.projectionMatrix=camera.combined
        batch.begin()
        lootSystem.drops.filter { d -> !(hideWhiteLoot && d.item?.rarity==Rarity.NORMAL) && !(hideBlueLoot && d.item?.rarity==Rarity.MAGIC) }.forEach { d ->
            val label=when {
                d.item!=null -> d.item!!.displayName()
                d.gold>0 -> "${d.gold} золота"
                d.potion -> "Зелье здоровья"
                else -> ""
            }
            font.color=when(d.item?.rarity) {
                Rarity.MAGIC -> Color(0.35f,.62f,1f,1f)
                Rarity.RARE -> Color.GOLD
                Rarity.LEGENDARY -> Color.ORANGE
                else -> if(d.potion) Color.GREEN else Color.LIGHT_GRAY
            }
            font.data.setScale(.55f)
            if(label.isNotEmpty()) font.draw(batch,label,d.position.x-.55f,d.position.y+1.25f+(.55f-d.life*1.8f).coerceAtLeast(0f))
        }
        font.color=Color.WHITE
        font.data.setScale(1f)
        batch.end()
    }

    private fun tryPickupAtScreen(screenX:Int,screenY:Int) {
        val point=Vector3(screenX.toFloat(),screenY.toFloat(),0f)
        camera.unproject(point)
        if(!chestOpened && point.dst2(Vector3(chestPosition.x,chestPosition.y,0f))<1.8f*1.8f) {
            chestOpened=true
            lootSystem.drop(LootSource.CHEST,chestPosition.x,chestPosition.y,1)
            return
        }
        val drop=lootSystem.pickupAt(point.x,point.y,1.35f) ?: return
        if(drop.gold>0) gold+=drop.gold
        if(drop.potion) potionSystem.add()
        val item=drop.item
        if(item!=null && !inventory.add(item)) {
            lootSystem.drops.add(drop)
            return
        }
        lootSystem.release(drop)
    }

    private fun processInventoryTap() {
        val w=Gdx.graphics.width.toFloat()
        val h=Gdx.graphics.height.toFloat()
        val x=Gdx.input.x.toFloat()
        val y=h-Gdx.input.y
        if(y>h*.80f) { if(x<w*.22f) hideWhiteLoot=!hideWhiteLoot else if(x<w*.42f) hideBlueLoot=!hideBlueLoot; return }
        if(y<h*.20f) {
            val item=selectedItemId?.let { inventory.get(it) }
            when {
                x<w*.38f && item!=null -> {
                    val slot=when(item.type) {
                        ItemType.WEAPON -> EquipmentSlot.WEAPON
                        ItemType.HELMET -> EquipmentSlot.HELMET
                        ItemType.CHEST -> EquipmentSlot.CHEST
                        ItemType.GLOVES -> EquipmentSlot.GLOVES
                        ItemType.BOOTS -> EquipmentSlot.BOOTS
                        ItemType.BELT -> EquipmentSlot.BELT
                        ItemType.SHOULDERS -> EquipmentSlot.SHOULDERS
                        ItemType.AMULET -> EquipmentSlot.AMULET
                        ItemType.RING -> if(equipment.get(EquipmentSlot.RING_LEFT)==null) EquipmentSlot.RING_LEFT else EquipmentSlot.RING_RIGHT
                    }
                    inventory.remove(item.instanceId)
                    equipment.equip(item,slot)?.let { inventory.add(it) }
                    heroStats=StatsCalculator.calculate(baseStats,equipment)
                    world.player.maxHp=heroStats.maxHealth
                    world.player.hp=world.player.hp.coerceAtMost(world.player.maxHp)
                    selectedItemId=null
                }
                x in (w*.39f)..(w*.68f) && item!=null -> {
                    gold+=Merchant(itemGenerator).sell(item,gold)
                    inventory.remove(item.instanceId)
                    selectedItemId=null
                }
                x>w*.69f && item!=null -> {
                    inventory.remove(item.instanceId)
                    lootSystem.spawnItem(item,world.player.pos.x,world.player.pos.y)
                    selectedItemId=null
                }
                else -> inventoryOpen=false
            }
            return
        }
        val cell=min(w*.073f,h*.043f)
        val gx=((x-w*.05f)/cell).toInt()
        val gy=((y-h*.29f)/cell).toInt()
        val found=inventory.items().firstOrNull { item ->
            val pos=inventory.position(item.instanceId) ?: return@firstOrNull false
            gx>=pos.x && gx<pos.x+item.width && gy>=pos.y && gy<pos.y+item.height
        }
        if(found!=null) selectedItemId=found.instanceId
        else selectedItemId?.let { inventory.move(it,gx,gy) }
    }

    private fun processInventoryDrag() {
        val w=Gdx.graphics.width.toFloat()
        val h=Gdx.graphics.height.toFloat()
        val dx=controls.uiEndX-controls.uiStartX
        val dy=controls.uiEndY-controls.uiStartY
        if(kotlin.math.abs(dx)+kotlin.math.abs(dy)>18f) {
            val cell=min(w*.073f,h*.043f)
            val gx=((controls.uiEndX-w*.05f)/cell).toInt()
            val gy=((controls.uiEndY-h*.29f)/cell).toInt()
            selectedItemId?.let { inventory.move(it,gx,gy) }
        }
        controls.uiReleased=false
    }

    private fun drawInventoryOverlay() {
        val w=Gdx.graphics.width.toFloat()
        val h=Gdx.graphics.height.toFloat()
        val hud=OrthographicCamera()
        hud.setToOrtho(false,w,h)
        shapes.projectionMatrix=hud.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(0f,0f,0f,.90f)
        shapes.rect(w*.025f,h*.12f,w*.95f,h*.78f)
        val cell=min(w*.073f,h*.043f)
        val left=w*.05f
        val bottom=h*.29f
        for(y in 0 until 6) for(x in 0 until 10) {
            shapes.color=Color(.18f,.19f,.20f,1f)
            shapes.rect(left+x*cell,bottom+y*cell,cell-2f,cell-2f)
        }
        inventory.items().forEach { item ->
            val pos=inventory.position(item.instanceId) ?: return@forEach
            shapes.color=when(item.rarity) {
                Rarity.NORMAL -> Color.LIGHT_GRAY
                Rarity.MAGIC -> Color(0.25f,.52f,1f,1f)
                Rarity.RARE -> Color.GOLD
                Rarity.LEGENDARY -> Color.ORANGE
            }
            shapes.rect(left+pos.x*cell+2f,bottom+pos.y*cell+2f,item.width*cell-5f,item.height*cell-5f)
            if(selectedItemId==item.instanceId) {
                shapes.color=Color.WHITE
                shapes.rect(left+pos.x*cell,bottom+pos.y*cell,item.width*cell-2f,3f)
            }
        }
        shapes.end()
        batch.projectionMatrix=hud.combined
        batch.begin()
        font.color=Color.WHITE
        font.data.setScale(1.05f)
        font.draw(batch,"ИНВЕНТАРЬ 10×6",w*.06f,h*.86f)
        font.draw(batch,"Золото: $gold   Зелья: ${potionSystem.count}",w*.53f,h*.86f)
        font.data.setScale(.58f)
        font.draw(batch,if(hideWhiteLoot) "Белые: СКРЫТЫ" else "Белые: ВИДНЫ",w*.06f,h*.81f)
        font.draw(batch,if(hideBlueLoot) "Синие: СКРЫТЫ" else "Синие: ВИДНЫ",w*.27f,h*.81f)
        font.data.setScale(.62f)
        font.draw(batch,"ЭКИПИРОВКА",w*.77f,h*.78f)
        EquipmentSlot.values().forEachIndexed { index,slot ->
            val equipped=equipment.get(slot)
            font.color=if(equipped==null) Color.GRAY else Color.WHITE
            font.draw(batch,"${slot.name}: ${equipped?.displayName() ?: "—"}",w*.75f,h*(.73f-index*.047f))
        }
        font.color=Color.WHITE
        val selected=selectedItemId?.let { inventory.get(it) }
        if(selected!=null) {
            font.data.setScale(.68f)
            font.draw(batch,selected.displayName(),w*.06f,h*.25f)
            font.draw(batch,"Ур. ${selected.itemLevel}  Броня +${selected.baseArmor.toInt()}  Урон +${selected.baseDamage.toInt()}",w*.06f,h*.21f)
            font.draw(batch,selected.affixes.joinToString("  ") { "${it.name} +${"%.1f".format(it.value)}" },w*.06f,h*.17f)
            if(selected.legendaryDescription.isNotEmpty()) font.draw(batch,selected.legendaryDescription,w*.06f,h*.10f)
            val slot=when(selected.type) {
                ItemType.WEAPON -> EquipmentSlot.WEAPON
                ItemType.HELMET -> EquipmentSlot.HELMET
                ItemType.CHEST -> EquipmentSlot.CHEST
                ItemType.GLOVES -> EquipmentSlot.GLOVES
                ItemType.BOOTS -> EquipmentSlot.BOOTS
                ItemType.BELT -> EquipmentSlot.BELT
                ItemType.SHOULDERS -> EquipmentSlot.SHOULDERS
                ItemType.AMULET -> EquipmentSlot.AMULET
                ItemType.RING -> EquipmentSlot.RING_LEFT
            }
            val worn=equipment.get(slot)
            if(worn!=null) {
                val delta=(selected.baseDamage+selected.baseArmor+selected.total(StatType.STRENGTH))-(worn.baseDamage+worn.baseArmor+worn.total(StatType.STRENGTH))
                font.color=if(delta>=0f) Color.GREEN else Color.RED
                font.draw(batch,if(delta>=0f) "↑ Лучше по базовым характеристикам" else "↓ Надетый предмет сильнее",w*.06f,h*.13f)
            }
        }
        font.color=Color.WHITE
        font.draw(batch,"Урон: "+heroStats.damage.toInt()+"  Броня: "+heroStats.armor.toInt()+"  Крит: "+(heroStats.critChance*100).toInt()+"%",w*.75f,h*.22f)
        font.data.setScale(.55f)
        font.draw(batch,"Огонь "+heroStats.fireResistance.toInt()+"  Лёд "+heroStats.coldResistance.toInt()+"  Молния "+heroStats.lightningResistance.toInt()+"  Яд "+heroStats.poisonResistance.toInt(),w*.75f,h*.18f)
        font.data.setScale(.72f)
        font.draw(batch,"НАДЕТЬ",w*.08f,h*.145f)
        font.draw(batch,"ПРОДАТЬ",w*.43f,h*.145f)
        font.draw(batch,"ВЫБРОСИТЬ",w*.73f,h*.145f)
        font.data.setScale(1f)
        font.color=Color.WHITE
        batch.end()
    }


    private fun processTownTap() {
        val w=Gdx.graphics.width.toFloat()
        val h=Gdx.graphics.height.toFloat()
        val x=Gdx.input.x.toFloat()
        val y=h-Gdx.input.y
        if(y<h*.22f && x<w*.28f && townPanel!=TownPanel.HUB) { townPanel=TownPanel.HUB; selectedShopItemId=null; selectedSmithItemId=null; return }
        when(townPanel) {
            TownPanel.HUB -> {
                if(y in (h*.32f)..(h*.72f)) {
                    if(x<w*.5f) { townPanel=TownPanel.MERCHANT; selectedShopItemId=null }
                    else { townPanel=TownPanel.BLACKSMITH; selectedSmithItemId=null }
                } else if(y<h*.22f) townOpen=false
            }
            TownPanel.MERCHANT -> {
                if(y>h*.80f && x>w*.70f) { merchant.refresh(1); selectedShopItemId=null; return }
                if(y<h*.22f && x>w*.30f) {
                    val id=selectedShopItemId
                    if(id!=null) {
                        val bought=merchant.buy(id,gold)
                        val item=bought.first
                        if(item!=null) {
                            gold=bought.second
                            if(!inventory.add(item)) lootSystem.spawnItem(item,world.player.pos.x,world.player.pos.y)
                            selectedShopItemId=null
                        }
                    }
                } else {
                    val index=((h*.79f-y)/(h*.075f)).toInt()
                    selectedShopItemId=merchant.stock().getOrNull(index)?.instanceId
                }
            }
            TownPanel.BLACKSMITH -> {
                if(y<h*.22f && x<w*.28f) { townPanel=TownPanel.HUB; return }
                if(y<h*.22f) {
                    val item=selectedSmithItemId?.let { inventory.get(it) }
                    if(item!=null && x<w*.63f) {
                        val newGold=blacksmith.upgrade(item,gold)
                        if(newGold!=null) { gold=newGold; heroStats=StatsCalculator.calculate(baseStats,equipment) }
                    } else if(item!=null && x>=w*.63f && item.affixes.isNotEmpty()) {
                        val newAffix=itemGenerator.rerollAffix(item,0)
                        if(newAffix!=null) {
                            val newGold=blacksmith.reforge(item,0,newAffix,gold)
                            if(newGold!=null) { gold=newGold; heroStats=StatsCalculator.calculate(baseStats,equipment) }
                        }
                    }
                } else {
                    val index=((h*.79f-y)/(h*.075f)).toInt()
                    selectedSmithItemId=inventory.items().getOrNull(index)?.instanceId
                }
            }
        }
    }

    private fun drawTownOverlay() {
        val w=Gdx.graphics.width.toFloat()
        val h=Gdx.graphics.height.toFloat()
        val hud=OrthographicCamera()
        hud.setToOrtho(false,w,h)
        shapes.projectionMatrix=hud.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.035f,.055f,.045f,.97f)
        shapes.rect(w*.025f,h*.12f,w*.95f,h*.78f)
        shapes.color=Color(.22f,.16f,.10f,1f)
        shapes.rect(w*.08f,h*.28f,w*.84f,h*.08f)
        if(townPanel==TownPanel.HUB) {
            shapes.color=Color(.48f,.32f,.16f,1f); shapes.rect(w*.17f,h*.46f,w*.18f,h*.18f)
            shapes.color=Color(.30f,.34f,.42f,1f); shapes.rect(w*.65f,h*.46f,w*.18f,h*.18f)
            shapes.color=Color(.85f,.68f,.45f,1f); shapes.circle(w*.26f,h*.67f,w*.035f)
            shapes.color=Color(.78f,.82f,.90f,1f); shapes.circle(w*.74f,h*.67f,w*.035f)
        }
        shapes.end()
        batch.projectionMatrix=hud.combined
        batch.begin()
        font.color=Color.WHITE
        font.data.setScale(1.15f)
        val heading=when(townPanel) {
            TownPanel.HUB -> "ТИХАЯ ПРИСТАНЬ"
            TownPanel.MERCHANT -> "ТОРГОВЕЦ"
            TownPanel.BLACKSMITH -> "КУЗНЕЦ"
        }
        font.draw(batch,heading,w*.08f,h*.85f)
        font.data.setScale(.78f)
        font.draw(batch,"Золото: $gold",w*.70f,h*.85f)
        when(townPanel) {
            TownPanel.HUB -> {
                font.draw(batch,"ТОРГОВЕЦ",w*.18f,h*.40f)
                font.draw(batch,"КУЗНЕЦ",w*.68f,h*.40f)
                font.draw(batch,"Коснись NPC, чтобы открыть услуги",w*.18f,h*.22f)
            }
            TownPanel.MERCHANT -> {
                merchant.stock().forEachIndexed { index,item ->
                    val color=when(item.rarity) {
                        Rarity.NORMAL -> Color.LIGHT_GRAY
                        Rarity.MAGIC -> Color(0.35f,.62f,1f,1f)
                        Rarity.RARE -> Color.GOLD
                        Rarity.LEGENDARY -> Color.ORANGE
                    }
                    font.color=if(selectedShopItemId==item.instanceId) Color.GREEN else color
                    font.draw(batch,"${index+1}. ${item.displayName()}  Ур.${item.itemLevel}  ${merchant.price(item)} зол.",w*.09f,h*(.79f-index*.075f))
                }
                font.color=Color.WHITE
                font.draw(batch,"ОБНОВИТЬ",w*.72f,h*.81f)
                font.draw(batch,"НАЗАД",w*.08f,h*.16f)
                font.draw(batch,"ВЫБРАТЬ И КУПИТЬ",w*.48f,h*.16f)
            }
            TownPanel.BLACKSMITH -> {
                inventory.items().forEachIndexed { index,item ->
                    font.color=if(selectedSmithItemId==item.instanceId) Color.GREEN else Color.WHITE
                    font.draw(batch,"${index+1}. ${item.displayName()}  +${item.upgradeLevel}",w*.09f,h*(.79f-index*.075f))
                }
                font.color=Color.WHITE
                val selected=selectedSmithItemId?.let { inventory.get(it) }
                if(selected!=null) font.draw(batch,"Выбрано: ${selected.displayName()}  аффиксов: ${selected.affixes.size}",w*.08f,h*.25f)
                font.draw(batch,"НАЗАД",w*.06f,h*.16f)
                font.draw(batch,"УЛУЧШИТЬ",w*.38f,h*.16f)
                font.draw(batch,"ПЕРЕКОВАТЬ",w*.68f,h*.16f)
            }
        }
        font.data.setScale(1f)
        font.color=Color.WHITE
        batch.end()
    }

    private fun drawActorSprites() {
        batch.projectionMatrix=camera.combined
        batch.begin()
        world.enemies.forEach { e ->
            if(e.alive) {
                val texture=if(e.elite) skeletonTexture else enemyTextures[e.kind]
                if(texture!=null) {
                    val size=when(e.kind) { EnemyKind.MELEE -> 1.55f; EnemyKind.RANGED -> 1.48f; EnemyKind.FAST -> 1.38f }
                    batch.draw(texture,e.pos.x-size/2f,e.pos.y-.28f,size,size*1.2f)
                }
            }
        }
        val p=world.player
        val playerTexture=warriorTexture
        if(playerTexture!=null) {
            batch.color=if(p.invulnerable>0f) Color(.65f,.82f,1f,1f) else Color.WHITE
            batch.draw(playerTexture,p.pos.x-.78f,p.pos.y-.34f,1.56f,1.88f)
            batch.color=Color.WHITE
        }
        batch.end()
        // Enemies without a dedicated texture keep a colored, readable fallback sprite.
        shapes.projectionMatrix=camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Filled)
        world.enemies.forEach { e ->
            if(e.alive && enemyTextures[e.kind]==null) drawEnemy(e)
        }
        shapes.end()
    }
    private fun drawAttackEffect() {
        val p=world.player
        val progress=(attackEffectTimer/.20f).coerceIn(0f,1f)
        val radius=.72f + (1f-progress)*.30f
        val start=attackAngle-58f
        shapes.projectionMatrix=camera.combined
        shapes.begin(ShapeRenderer.ShapeType.Line)
        shapes.color=Color(1f,.78f,.30f,progress)
        shapes.arc(p.pos.x,p.pos.y+.12f,radius,start,116f,24)
        shapes.color=Color(1f,.96f,.72f,progress)
        shapes.arc(p.pos.x,p.pos.y+.12f,radius*.78f,start+8f,100f,20)
        shapes.end()
    }
    private fun drawEnemy(e:Enemy) {
        shapes.color=Color(.04f,.04f,.04f,1f); shapes.ellipse(e.pos.x-.32f,e.pos.y-.18f,.64f,.30f)
        shapes.color=when(e.kind) { EnemyKind.MELEE -> Color(.65f,.17f,.15f,1f); EnemyKind.RANGED -> Color(.55f,.30f,.72f,1f); EnemyKind.FAST -> Color(.9f,.53f,.12f,1f) }
        shapes.circle(e.pos.x,e.pos.y+.15f,if(e.kind==EnemyKind.FAST) .25f else .33f)
        shapes.color=Color(.18f,.1f,.08f,1f); shapes.rect(e.pos.x-.22f,e.pos.y-.32f,.44f,.17f)
    }
    private fun drawPlayer() {
        val p=world.player
        shapes.color=Color(.04f,.04f,.04f,1f); shapes.ellipse(p.pos.x-.4f,p.pos.y-.2f,.8f,.36f)
        shapes.color=if(p.invulnerable>0f) Color.SKY else Color(.25f,.42f,.58f,1f)
        shapes.circle(p.pos.x,p.pos.y+.12f,.37f)
        shapes.color=Color.LIGHT_GRAY; shapes.rect(p.pos.x+.22f,p.pos.y-.04f,.12f,.72f)
        shapes.color=Color(.82f,.7f,.48f,1f); shapes.circle(p.pos.x,p.pos.y+.44f,.19f)
    }
    private fun drawHud() {
        val w=Gdx.graphics.width.toFloat(); val h=Gdx.graphics.height.toFloat()
        val hud=OrthographicCamera(); hud.setToOrtho(false,w,h)
        shapes.projectionMatrix=hud.combined; shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(.05f,.05f,.06f,.82f); shapes.rect(12f,h-78f,w-24f,64f)
        shapes.color=Color(.22f,.04f,.05f,1f); shapes.rect(24f,h-54f,w*.31f,20f)
        shapes.color=Color(.78f,.12f,.12f,1f); shapes.rect(24f,h-54f,w*.31f*(world.player.hp/world.player.maxHp).coerceIn(0f,1f),20f)
        shapes.color=Color(.10f,.10f,.10f,1f); shapes.rect(24f,h-69f,w*.31f,7f)
        shapes.color=Color(.95f,.52f,.08f,1f); shapes.rect(24f,h-69f,w*.31f*(world.player.rage/world.player.maxRage).coerceIn(0f,1f),7f)
        val stick=h*.054f
        shapes.color=Color(.12f,.14f,.17f,.72f); shapes.circle(w*.18f,h*.18f,stick)
        shapes.color=Color(.58f,.62f,.66f,.78f); shapes.circle(w*.18f+controls.move.x*stick*.55f,h*.18f+controls.move.y*stick*.55f,stick*.34f)
        button(w*.86f,h*.20f,h*.031f,Color(.72f,.13f,.12f,1f))
        button(w*.70f,h*.36f,h*.024f,if(areaCd>0f||world.player.rage<balance.rageCost) Color.DARK_GRAY else Color(.7f,.39f,.08f,1f))
        button(w*.87f,h*.43f,h*.024f,if(dashCd>0f||world.player.rage<balance.rageCost) Color.DARK_GRAY else Color(.12f,.42f,.7f,1f))
        shapes.color=Color(.1f,.1f,.1f,.8f); shapes.rect(w-56f,h-52f,42f,38f)
        shapes.color=Color(.12f,.25f,.16f,.95f); shapes.rect(w*.70f,h-52f,42f,38f)
        shapes.color=Color(.22f,.16f,.07f,.95f); shapes.rect(w*.52f,h-52f,42f,38f)
        shapes.color=Color(.18f,.18f,.30f,.95f); shapes.rect(w*.34f,h-52f,42f,38f)
        shapes.end()
        batch.projectionMatrix=hud.combined; batch.begin()
        font.color=Color.WHITE; font.data.setScale(1f)
        font.draw(batch,"ЗДОРОВЬЕ ${world.player.hp.toInt()} / ${world.player.maxHp.toInt()}",26f,h-31f)
        font.draw(batch,"ЯРОСТЬ ${world.player.rage.toInt()}",26f,h-63f)
        font.data.setScale(.58f)
        font.draw(batch,"АТАКА",w*.815f,h*.105f)
        font.draw(batch,"ВИХРЬ",w*.665f,h*.285f)
        font.draw(batch,"РЫВОК",w*.825f,h*.355f)
        font.draw(batch,"II",w-47f,h-27f)
        font.draw(batch,"СУМКА",w*.695f,h-27f)
        font.draw(batch,"ЗЕЛЬЕ",w*.515f,h-27f)
        font.draw(batch,"ГОРОД",w*.335f,h-27f)
        batch.end()
    }
    private fun button(x:Float,y:Float,r:Float,color:Color) {
        shapes.color=Color(.02f,.02f,.02f,.75f); shapes.circle(x,y,r+5f)
        shapes.color=color; shapes.circle(x,y,r)
    }
    private fun drawOverlay() {
        val cam=OrthographicCamera(); cam.setToOrtho(false,Gdx.graphics.width.toFloat(),Gdx.graphics.height.toFloat())
        shapes.projectionMatrix=cam.combined; shapes.begin(ShapeRenderer.ShapeType.Filled)
        shapes.color=Color(0f,0f,0f,.68f); shapes.rect(0f,0f,Gdx.graphics.width.toFloat(),Gdx.graphics.height.toFloat())
        shapes.end()
        batch.projectionMatrix=cam.combined; batch.begin(); font.color=Color.WHITE; font.data.setScale(2f)
        font.draw(batch,if(world.dead) "ПОРАЖЕНИЕ — НАЖМИТЕ ДЛЯ ПОВТОРА" else "ПАУЗА",Gdx.graphics.width*.12f,Gdx.graphics.height*.52f)
        font.data.setScale(1f); batch.end()
    }
    override fun resize(width:Int,height:Int) {
        if(width<=0||height<=0) return
        if(::camera.isInitialized) { camera.viewportWidth=20f; camera.viewportHeight=20f*height/width; camera.update() }
        if(::controls.isInitialized) controls.resize(width,height)
    }
    override fun dispose() { if(::shapes.isInitialized) shapes.dispose(); if(::batch.isInitialized) batch.dispose(); if(::font.isInitialized) font.dispose(); forestAtlas?.dispose(); warriorTexture?.dispose(); skeletonTexture?.dispose(); enemyTextures.values.forEach { it.dispose() }; mapRenderer?.dispose(); tiledMap?.dispose() }
}
