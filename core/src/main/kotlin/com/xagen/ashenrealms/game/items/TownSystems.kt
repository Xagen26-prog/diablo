package com.xagen.ashenrealms.game.items

class Merchant(private val generator:ItemGenerator,private val stockCount:Int=8) {
    private val stock=mutableListOf<ItemInstance>()
    private var refreshCounter=0
    fun stock():List<ItemInstance> = stock.toList()
    fun refresh(level:Int) {
        stock.clear()
        repeat(stockCount) { generator.generate(level,when(it%4) { 0->Rarity.NORMAL; 1->Rarity.MAGIC; 2->Rarity.MAGIC; else->Rarity.RARE })?.let(stock::add) }
        refreshCounter++
    }
    fun refreshCount()=refreshCounter
    fun buy(id:Long,gold:Int):Pair<ItemInstance?,Int> {
        val item=stock.firstOrNull { it.instanceId==id } ?: return null to gold
        val price=price(item)
        if(gold<price) return null to gold
        stock.remove(item)
        return item to gold-price
    }
    fun sell(item:ItemInstance,gold:Int):Int=gold+(price(item)/3).coerceAtLeast(1)
    fun price(item:ItemInstance):Int {
        val rarity=when(item.rarity) { Rarity.NORMAL->1; Rarity.MAGIC->3; Rarity.RARE->8; Rarity.LEGENDARY->30 }
        return (rarity*item.itemLevel*12*(1+item.upgradeLevel*.5f)).toInt().coerceAtLeast(1)
    }
}
enum class TownPanel { HUB, MERCHANT, BLACKSMITH }

class Blacksmith(private val upgradeCostPerLevel:Int=35,private val reforgeCostPerLevel:Int=50,private val maxUpgradeLevel:Int=5) {
    fun upgrade(item:ItemInstance,gold:Int):Int? {
        val cost=(item.itemLevel*upgradeCostPerLevel*(item.upgradeLevel+1)).coerceAtLeast(1)
        if(gold<cost||item.upgradeLevel>=maxUpgradeLevel) return null
        item.upgradeLevel++
        return gold-cost
    }
    fun reforge(item:ItemInstance,affixIndex:Int,newAffix:ItemAffix,gold:Int):Int? {
        val cost=item.itemLevel*reforgeCostPerLevel
        if(gold<cost||affixIndex !in item.affixes.indices) return null
        val changed=item.affixes.toMutableList()
        changed[affixIndex]=newAffix
        item.affixes=changed
        return gold-cost
    }
}
