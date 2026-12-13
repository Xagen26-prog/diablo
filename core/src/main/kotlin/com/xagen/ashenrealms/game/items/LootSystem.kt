package com.xagen.ashenrealms.game.items

import com.badlogic.gdx.utils.Pool
import com.badlogic.gdx.utils.Array
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.utils.JsonReader
import com.badlogic.gdx.Gdx
import kotlin.random.Random

enum class LootSource { NORMAL_ENEMY, ELITE, CHEST }
class GroundDrop:Pool.Poolable {
    val position=Vector2()
    var item:ItemInstance?=null
    var gold:Int=0
    var potion:Boolean=false
    var life=0f
    var bobPhase=0f
    fun init(x:Float,y:Float,item:ItemInstance?,gold:Int,potion:Boolean) {
        position.set(x,y); this.item=item; this.gold=gold; this.potion=potion; life=0f; bobPhase=0f
    }
    override fun reset() { position.setZero(); item=null; gold=0; potion=false; life=0f; bobPhase=0f }
}
data class DropChance(val normal:Float,val magic:Float,val rare:Float,val legendary:Float,val goldMin:Int,val goldMax:Int,val potion:Float,val goldChance:Float=.72f)
class LootSystem(private val generator:ItemGenerator,seed:Long=System.nanoTime()) {
    private val random=Random(seed)
    private val pool=object:Pool<GroundDrop>(24,100) { override fun newObject()=GroundDrop() }
    val drops=Array<GroundDrop>()
    private val tables=mutableMapOf<LootSource,DropChance>()
    init {
        try {
            val root=JsonReader().parse(Gdx.files.internal("data/drops.json"))
            for(source in LootSource.values()) {
                val key=source.name.lowercase()
                val v=root.get(key)
                if(v!=null) tables[source]=DropChance(v.getFloat("normal"),v.getFloat("magic"),v.getFloat("rare"),v.getFloat("legendary"),v.getInt("goldMin"),v.getInt("goldMax"),v.getFloat("potion"),v.getFloat("goldChance",.72f))
            }
        } catch (_:Exception) { }
        if(tables.isEmpty()) {
            tables[LootSource.NORMAL_ENEMY]=DropChance(.48f,.12f,.025f,.002f,2,8,.06f,.72f)
            tables[LootSource.ELITE]=DropChance(.35f,.38f,.22f,.05f,15,35,.18f,.95f)
            tables[LootSource.CHEST]=DropChance(.1f,.45f,.35f,.1f,20,60,.12f,1f)
        }
    }
    fun drop(source:LootSource,x:Float,y:Float,level:Int) {
        val t=tables[source] ?: return
        val gold=if(random.nextFloat()<t.goldChance) t.goldMin+random.nextInt((t.goldMax-t.goldMin+1).coerceAtLeast(1)) else 0
        val potion=random.nextFloat()<t.potion
        val r=random.nextFloat()
        val roll=r
        val rarity=when {
            roll<t.normal -> Rarity.NORMAL
            roll<t.normal+t.magic -> Rarity.MAGIC
            roll<t.normal+t.magic+t.rare -> Rarity.RARE
            roll<t.normal+t.magic+t.rare+t.legendary -> Rarity.LEGENDARY
            else -> null
        }
        val item=rarity?.let { generator.generate(level,it) }
        if(item!=null||gold>0||potion) drops.add(pool.obtain().also { it.init(x,y,item,gold,potion) })
    }
    fun spawnItem(item:ItemInstance,x:Float,y:Float) { drops.add(pool.obtain().also { it.init(x,y,item,0,false) }) }
    fun spawnGold(amount:Int,x:Float,y:Float) { if(amount>0) drops.add(pool.obtain().also { it.init(x,y,null,amount,false) }) }
    fun update(dt:Float) {
        val iterator=drops.iterator()
        while(iterator.hasNext()) { val d=iterator.next(); d.life+=dt; d.bobPhase+=dt*3f }
    }
    fun pickupAt(x:Float,y:Float,radius:Float=1.15f):GroundDrop? {
        val d=drops.firstOrNull { it.position.dst2(x,y)<=radius*radius } ?: return null
        drops.removeValue(d,true)
        return d
    }
    fun release(drop:GroundDrop) { pool.free(drop) }
    fun clear() { drops.forEach { pool.free(it) }; drops.clear() }
}
