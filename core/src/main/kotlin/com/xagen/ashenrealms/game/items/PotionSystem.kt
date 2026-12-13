package com.xagen.ashenrealms.game.items

class PotionSystem(private val cooldownSeconds:Float=12f,private val healFraction:Float=.35f) {
    var count:Int=0
        private set
    var cooldown:Float=0f
        private set
    fun add(amount:Int=1) { count=(count+amount).coerceAtMost(9) }
    fun update(dt:Float) { cooldown=(cooldown-dt).coerceAtLeast(0f) }
    fun use(currentHp:Float,maxHp:Float):Float {
        if(count<=0||cooldown>0f||currentHp>=maxHp) return currentHp
        count--; cooldown=cooldownSeconds
        return (currentHp+maxHp*healFraction).coerceAtMost(maxHp)
    }
    fun ready()=count>0&&cooldown<=0f
}
