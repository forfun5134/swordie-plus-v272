package net.swordie.ms.constants.lootconstants.common

import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.life.drop.DropInfo

/** The recovery potions every boss drops, with the amount range a kill gives. */
object PotionsLootConstants {

    @JvmField
    val POTIONS_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        add(DropInfo(ItemConstants.POWER_ELIXIR, 7000, 15, 30))
        add(DropInfo(ItemConstants.REINDEER_MILK, 7000, 15, 30))
        add(DropInfo(ItemConstants.ELIXIR, 7000, 15, 30))
        add(DropInfo(ItemConstants.SUNRISE_DEW, 7000, 15, 30))
        add(DropInfo(ItemConstants.SUNSET_DEW, 7000, 15, 30))
    }
}
