package net.swordie.ms.constants.lootconstants.common

import net.swordie.ms.life.drop.DropInfo

/** The extra loot the Mechanic and Evan boss fights add on top of their normal drops. */
object MechEvanAdditionLootConstants {

    @JvmField
    val EVAN_GOLD_ADDITION_LOOT: MutableList<DropInfo> = java.util.Arrays.asList(
        DropInfo(1942001, 1000), // Gold Mask
        DropInfo(1952001, 1000), // Gold Pendant
        DropInfo(1962001, 1000), // Gold Wings
        DropInfo(1972001, 1000), // Gold Tail
    )

    @JvmField
    val MECH_PURE_GOLD_ADDITION_LOOT: MutableList<DropInfo> = java.util.Arrays.asList(
        DropInfo(1612004, 1000), // Pure Gold Engine
        DropInfo(1622004, 1000), // Pure Gold Machine Arm
        DropInfo(1632003, 1000), // Pure Gold Machine Leg
        DropInfo(1642002, 1000), // Pure Gold Body Frame
        DropInfo(1652004, 1000), // Pure Gold Transistor
    )
}
