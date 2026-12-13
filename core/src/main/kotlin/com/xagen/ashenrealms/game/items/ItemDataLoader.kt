package com.xagen.ashenrealms.game.items

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.JsonReader

object ItemDataLoader {
    fun load(path:String = "data/items.json"):ItemRollConfig {
        val root=JsonReader().parse(Gdx.files.internal(path))
        val bases=mutableListOf<BaseItemDefinition>()
        val baseArray=root.get("baseItems")
        for(v in baseArray) {
            bases += BaseItemDefinition(
                v.getString("id"), v.getString("name"), ItemType.valueOf(v.getString("type")),
                v.getInt("minLevel",1), v.getInt("width",1), v.getInt("height",1),
                v.getFloat("damage",0f), v.getFloat("armor",0f),
                v.get("affixes")?.let { a -> a.map { it.asString() } } ?: emptyList()
            )
        }
        val affixes=mutableListOf<AffixDefinition>()
        for(v in root.get("affixes")) {
            affixes += AffixDefinition(
                v.getString("id"),v.getString("name"),StatType.valueOf(v.getString("stat")),
                v.getFloat("minPerLevel"),v.getFloat("maxPerLevel"),v.getFloat("levelScale",1f)
            )
        }
        val legends=mutableListOf<LegendaryDefinition>()
        for(v in root.get("legendaries")) {
            legends += LegendaryDefinition(
                v.getString("id"),v.getString("baseId"),v.getString("name"),v.getInt("minLevel",1),
                v.getFloat("damageBonus",0f),v.getFloat("armorBonus",0f),
                UniqueEffect.valueOf(v.getString("effect")),v.getString("description")
            )
        }
        return ItemRollConfig(bases,affixes,legends)
    }
}
