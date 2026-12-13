package com.xagen.ashenrealms.game.items

enum class ItemType { WEAPON, HELMET, CHEST, GLOVES, BOOTS, BELT, SHOULDERS, AMULET, RING }
enum class Rarity(val displayName:String, val colorHex:String, val minAffixes:Int, val maxAffixes:Int) {
    NORMAL("Обычный", "D9D9D9", 0, 0),
    MAGIC("Магический", "579BFF", 2, 3),
    RARE("Редкий", "FFD34E", 4, 6),
    LEGENDARY("Легендарный", "FF9A32", 0, 0)
}
enum class StatType {
    STRENGTH, DEXTERITY, INTELLIGENCE, VITALITY, CRIT_CHANCE, ATTACK_SPEED,
    ARMOR, FIRE_RESIST, COLD_RESIST, LIGHTNING_RESIST, POISON_RESIST,
    WEAPON_DAMAGE, LIFE_ON_HIT, MAX_HEALTH
}
enum class UniqueEffect { NONE, LIGHTNING_EVERY_FIFTH_HIT, HEAL_ON_ELITE_KILL, WHIRLWIND_ECHO, DASH_BURN, CRITICAL_BLEED, RAGE_ON_HIT }

data class AffixDefinition(
    val id:String, val name:String, val stat:StatType,
    val minPerLevel:Float, val maxPerLevel:Float, val levelScale:Float = 1f
)
data class BaseItemDefinition(
    val id:String, val name:String, val type:ItemType, val minLevel:Int,
    val width:Int, val height:Int, val baseDamage:Float = 0f, val baseArmor:Float = 0f,
    val allowedAffixes:List<String> = emptyList()
)
data class ItemAffix(val id:String, val name:String, val stat:StatType, val value:Float)
data class ItemInstance(
    val instanceId:Long, val baseId:String, val name:String, val type:ItemType,
    val rarity:Rarity, val itemLevel:Int, val width:Int, val height:Int,
    val baseDamage:Float, val baseArmor:Float, var affixes:List<ItemAffix>,
    val legendaryEffect:UniqueEffect = UniqueEffect.NONE, var upgradeLevel:Int = 0, val legendaryDescription:String = ""
) {
    fun total(stat:StatType):Float = affixes.filter { it.stat==stat }.sumOf { it.value.toDouble() }.toFloat()
    fun displayName():String = if(rarity==Rarity.LEGENDARY) name else when(rarity) {
        Rarity.NORMAL -> name
        Rarity.MAGIC -> "$name магический"
        Rarity.RARE -> "$name редкий"
        Rarity.LEGENDARY -> name
    }
}
data class ItemRollConfig(
    val bases:List<BaseItemDefinition>,
    val affixes:List<AffixDefinition>,
    val legendary:List<LegendaryDefinition>,
    val rarityWeights:Map<Rarity,Int> = mapOf(Rarity.NORMAL to 650,Rarity.MAGIC to 250,Rarity.RARE to 90,Rarity.LEGENDARY to 10),
    val itemLevelScale:Float = .075f,
    val upgradeCostPerLevel:Int = 35,
    val reforgeCostPerLevel:Int = 50,
    val maxUpgradeLevel:Int = 5,
    val merchantStockCount:Int = 8
)
data class LegendaryDefinition(
    val id:String, val baseId:String, val name:String, val minLevel:Int,
    val damageBonus:Float, val armorBonus:Float, val effect:UniqueEffect,
    val description:String
)
