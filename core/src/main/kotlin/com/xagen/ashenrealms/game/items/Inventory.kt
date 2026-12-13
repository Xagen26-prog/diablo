package com.xagen.ashenrealms.game.items

data class InventoryCell(val itemId:Long, val x:Int, val y:Int)
enum class EquipmentSlot { WEAPON, HELMET, CHEST, GLOVES, BOOTS, BELT, SHOULDERS, AMULET, RING_LEFT, RING_RIGHT }

class InventoryGrid(val columns:Int=10,val rows:Int=6) {
    private val cells=mutableMapOf<Long,InventoryCell>()
    private val items=mutableMapOf<Long,ItemInstance>()
    fun items():List<ItemInstance> = cells.keys.mapNotNull { items[it] }
    fun get(id:Long):ItemInstance?=items[id]
    fun position(id:Long):InventoryCell?=cells[id]
    fun canPlace(item:ItemInstance,x:Int,y:Int,ignoreId:Long?=null):Boolean {
        if(x<0||y<0||x+item.width>columns||y+item.height>rows) return false
        for((id,cell) in cells) {
            if(id==ignoreId) continue
            val other=items[id] ?: continue
            if(x<cell.x+other.width && x+item.width>cell.x && y<cell.y+other.height && y+item.height>cell.y) return false
        }
        return true
    }
    fun add(item:ItemInstance):Boolean {
        if(items.containsKey(item.instanceId)) return false
        for(y in 0 until rows) for(x in 0 until columns) if(canPlace(item,x,y)) {
            items[item.instanceId]=item; cells[item.instanceId]=InventoryCell(item.instanceId,x,y); return true
        }
        return false
    }
    fun move(id:Long,x:Int,y:Int):Boolean {
        val item=items[id] ?: return false
        if(!canPlace(item,x,y,id)) return false
        cells[id]=InventoryCell(id,x,y); return true
    }
    fun remove(id:Long):ItemInstance? { cells.remove(id); return items.remove(id) }
    fun isFullFor(item:ItemInstance):Boolean = !canPlace(item,0,0) && (0 until rows).none { y -> (0 until columns).any { x -> canPlace(item,x,y) } }
    fun clear() { cells.clear(); items.clear() }
}

class Equipment {
    private val equipped=mutableMapOf<EquipmentSlot,ItemInstance>()
    fun get(slot:EquipmentSlot):ItemInstance?=equipped[slot]
    fun all():Map<EquipmentSlot,ItemInstance> = equipped.toMap()
    fun equip(item:ItemInstance,slot:EquipmentSlot):ItemInstance? {
        val compatible=when(item.type) {
            ItemType.WEAPON -> slot==EquipmentSlot.WEAPON
            ItemType.HELMET -> slot==EquipmentSlot.HELMET
            ItemType.CHEST -> slot==EquipmentSlot.CHEST
            ItemType.GLOVES -> slot==EquipmentSlot.GLOVES
            ItemType.BOOTS -> slot==EquipmentSlot.BOOTS
            ItemType.BELT -> slot==EquipmentSlot.BELT
            ItemType.SHOULDERS -> slot==EquipmentSlot.SHOULDERS
            ItemType.AMULET -> slot==EquipmentSlot.AMULET
            ItemType.RING -> slot==EquipmentSlot.RING_LEFT||slot==EquipmentSlot.RING_RIGHT
        }
        if(!compatible) return null
        return equipped.put(slot,item)
    }
    fun remove(slot:EquipmentSlot):ItemInstance?=equipped.remove(slot)
}
