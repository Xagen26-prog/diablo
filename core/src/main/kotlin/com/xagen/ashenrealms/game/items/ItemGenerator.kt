package com.xagen.ashenrealms.game.items

import kotlin.random.Random
import java.util.concurrent.atomic.AtomicLong

class ItemGenerator(private val config:ItemRollConfig, seed:Long = System.nanoTime()) {
    private val random=Random(seed)
    private val ids=AtomicLong(seed)
    @Synchronized fun nextSeedState():Long = random.nextLong()
    @Synchronized fun generate(itemLevel:Int, rarity:Rarity? = null):ItemInstance? {
        val level=itemLevel.coerceAtLeast(1)
        val rolledRarity=rarity ?: rollRarity()
        val chosenRarity=if(rolledRarity==Rarity.LEGENDARY && config.legendary.none { it.minLevel<=level }) Rarity.RARE else rolledRarity
        if(chosenRarity==Rarity.LEGENDARY) {
            val possible=config.legendary.filter { it.minLevel<=level }
            val legendary=possible.randomOrNull(random)
            if(legendary!=null) {
                val base=config.bases.firstOrNull { it.id==legendary.baseId } ?: return null
                return ItemInstance(ids.incrementAndGet(),base.id,legendary.name,base.type,Rarity.LEGENDARY,
                    level,base.width,base.height,base.baseDamage+legendary.damageBonus*level/10f,
                    base.baseArmor+legendary.armorBonus*level/10f,emptyList(),legendary.effect)
            }
        }
        val bases=config.bases.filter { it.minLevel<=level }
        val base=bases.randomOrNull(random) ?: return null
        val available=config.affixes.filter { it.id in base.allowedAffixes }
        val count=when(chosenRarity) {
            Rarity.NORMAL -> 0
            Rarity.MAGIC -> 2+random.nextInt(2)
            Rarity.RARE -> 4+random.nextInt(3)
            Rarity.LEGENDARY -> 0
        }.coerceAtMost(available.size)
        val selected=available.shuffled(random).take(count)
        val rolled=selected.map { a ->
            val low=a.minPerLevel*level*a.levelScale
            val high=a.maxPerLevel*level*a.levelScale
            ItemAffix(a.id,a.name,a.stat,if(high<=low) low else low+random.nextFloat()*(high-low))
        }
        val levelScale=1f+(level-1)*.075f
        return ItemInstance(ids.incrementAndGet(),base.id,base.name,base.type,chosenRarity,level,
            base.width,base.height,base.baseDamage*levelScale,base.baseArmor*levelScale,rolled)
    }
    @Synchronized fun rerollAffix(item:ItemInstance,index:Int):ItemAffix? {
        val old=item.affixes.getOrNull(index) ?: return null
        val choices=config.affixes.filter { it.stat==old.stat && it.id!=old.id }.ifEmpty { config.affixes.filter { it.id!=old.id } }
        val a=choices.randomOrNull(random) ?: return null
        val low=a.minPerLevel*item.itemLevel*a.levelScale
        val high=a.maxPerLevel*item.itemLevel*a.levelScale
        return ItemAffix(a.id,a.name,a.stat,if(high<=low) low else low+random.nextFloat()*(high-low))
    }
    private fun rollRarity():Rarity {
        val r=random.nextInt(1000)
        return when { r<650 -> Rarity.NORMAL; r<900 -> Rarity.MAGIC; r<990 -> Rarity.RARE; else -> Rarity.LEGENDARY }
    }
}
