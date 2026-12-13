package com.xagen.ashenrealms.game.items

class Merchant(private val generator:ItemGenerator) {
    private val stock=mutableListOf<ItemInstance>()
    private var refreshCounter=0
    fun stock():List<ItemInstance> = stock.toList()
    fun refresh(level:Int) {
        stock.clear()
        repeat(8) { generator.generate(level,when(it%4) { 0->Rarity.NORMAL; 1->Rarity.MAGIC; 2->Rarity.MAGIC; else->Rarity.RARE })?.let(stock::add) }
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
class Blacksmith {
    fun upgrade(item:ItemInstance,gold:Int):Int? {
        val cost=(item.itemLevel*35*(item.upgradeLevel+1)).coerceAtLeast(1)
        if(gold<cost||item.upgradeLevel>=5) return null
        item.upgradeLevel++
        return gold-cost
    }
    fun reforge(item:ItemInstance,affixIndex:Int,newAffix:ItemAffix,gold:Int):Int? {
        val cost=item.itemLevel*50
        if(gold<cost||affixIndex !in item.affixes.indices) return null
        val changed=item.affixes.toMutableList()
        changed[affixIndex]=newAffix
        // ItemInstance is immutable for affixes; return the cost and let caller replace the item instance.
        return gold-cost
    }
}
