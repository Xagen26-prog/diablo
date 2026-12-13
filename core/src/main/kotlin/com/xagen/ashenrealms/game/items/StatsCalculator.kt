package com.xagen.ashenrealms.game.items

data class HeroBaseStats(
    val strength:Float=10f,val dexterity:Float=10f,val intelligence:Float=10f,
    val vitality:Float=10f,val maxHealth:Float=100f,val baseDamage:Float=18f,
    val baseArmor:Float=0f,val critChance:Float=.05f,val attackSpeed:Float=1f
)
data class HeroStats(
    val strength:Float,val dexterity:Float,val intelligence:Float,val vitality:Float,
    val maxHealth:Float,val weaponDamage:Float,val damage:Float,val armor:Float,
    val critChance:Float,val attackSpeed:Float,val fireResistance:Float,
    val coldResistance:Float,val lightningResistance:Float,val poisonResistance:Float,
    val lifeOnHit:Float
)
object StatsCalculator {
    fun calculate(base:HeroBaseStats,equipment:Equipment):HeroStats {
        val items=equipment.all().values
        fun sum(stat:StatType)=items.sumOf { it.total(stat).toDouble() }.toFloat()
        val strength=base.strength+sum(StatType.STRENGTH)
        val dex=base.dexterity+sum(StatType.DEXTERITY)
        val intel=base.intelligence+sum(StatType.INTELLIGENCE)
        val vitality=base.vitality+sum(StatType.VITALITY)
        val weapon=items.sumOf { (it.baseDamage*(1f+it.upgradeLevel*.15f)).toDouble() }.toFloat()+sum(StatType.WEAPON_DAMAGE)
        val armor=base.baseArmor+items.sumOf { (it.baseArmor*(1f+it.upgradeLevel*.15f)).toDouble() }.toFloat()+sum(StatType.ARMOR)
        val health=base.maxHealth+(vitality-base.vitality)*5f+sum(StatType.MAX_HEALTH)
        val mainStat=maxOf(strength,dex,intel)
        return HeroStats(strength,dex,intel,vitality,health,weapon,
            (base.baseDamage+weapon)*(1f+mainStat*.01f),
            armor,base.critChance+sum(StatType.CRIT_CHANCE)/100f,
            base.attackSpeed+sum(StatType.ATTACK_SPEED)/100f,
            sum(StatType.FIRE_RESIST),sum(StatType.COLD_RESIST),sum(StatType.LIGHTNING_RESIST),
            sum(StatType.POISON_RESIST),sum(StatType.LIFE_ON_HIT))
    }
}
