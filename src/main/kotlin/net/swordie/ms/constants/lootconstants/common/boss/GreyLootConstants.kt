package net.swordie.ms.constants.lootconstants.common.boss

import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.constants.lootconstants.common.MechEvanAdditionLootConstants
import net.swordie.ms.constants.lootconstants.common.PotionsLootConstants
import net.swordie.ms.life.drop.DropInfo

object GreyLootConstants {
    /**
     * Tier Grey 1
     * <p>
     * Boss:
     * - Zakum (Easy)
     */
    @JvmField
    val TIER_1_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        // Potions & Junk
        addAll(PotionsLootConstants.POTIONS_LOOT)

        // Crusader Coins
        add(DropInfo(ItemConstants.CRUSADER_COIN, 60_00, 2, 2))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 20_00, 2, 3))

        // Medal of Honor
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 20_00))

        // Spell Traces
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 60_00, 1000, 2000))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 30_00, 1000, 2000))
    }

    /**
     * Tier Grey 2
     * <p>
     * Boss:
     * - Zakum (Normal)
     * - Papulatus (Easy)
     * - Magnus (Easy)
     */
    @JvmField
    val TIER_2_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        // Potions & Junk
        addAll(PotionsLootConstants.POTIONS_LOOT)

        // Crusader Coins
        DropInfo(ItemConstants.CRUSADER_COIN, 60_00, 2, 3)
        DropInfo(ItemConstants.CRUSADER_COIN, 20_00, 2, 4)

        // Medal of Honor
        DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 30_00)
        DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 20_00)

        // Spell Traces
        DropInfo(ItemConstants.SPELL_TRACE_ID, 60_00, 1000, 1000)
        DropInfo(ItemConstants.SPELL_TRACE_ID, 30_00, 1000, 1000)

        // Rebirth Flame
        DropInfo(ItemConstants.REBIRTH_FLAME_110, 40_00)
    }

    /**
     * Tier Grey 3
     * <p>
     * Boss:
     * - Hilla (Normal)
     * - Horntail (Easy)
     * - Ranmaru (Normal)
     */
    @JvmField
    val TIER_3_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        // Potions & Junk
        addAll(PotionsLootConstants.POTIONS_LOOT)

        // Crusader Coins
        add(DropInfo(ItemConstants.CRUSADER_COIN, 60_00, 2, 6))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 20_00, 3, 6))

        // Medal of Honor
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 30_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 20_00))

        // Spell Traces
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 60_00, 1000, 1000))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 40_00, 1000, 1000))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 30_00, 1000, 1000))

        // Rebirth Flame
        add(DropInfo(ItemConstants.REBIRTH_FLAME_110, 50_00))
        add(DropInfo(ItemConstants.REBIRTH_FLAME_120, 20_00))

        // Mechanic and Evan Additional Equips
        addAll(MechEvanAdditionLootConstants.MECH_PURE_GOLD_ADDITION_LOOT)
        addAll(MechEvanAdditionLootConstants.EVAN_GOLD_ADDITION_LOOT)
    }

    /**
     * Tier Grey 4
     * <p>
     * Boss:
     * - Pierre (Normal)
     * - Von bon (Normal)
     * - Crimson Queen (Normal)
     * - Vellum (Normal)
     */
    @JvmField
    val TIER_4_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        // Potions & Junk
        addAll(PotionsLootConstants.POTIONS_LOOT)

        // Crusader Coins
        add(DropInfo(ItemConstants.CRUSADER_COIN, 60_00, 2, 3))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 30_00, 2, 3))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 30_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 20_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 10_00, 2, 4))

        // Medal of Honor
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 60_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 30_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 30_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 20_00))

        // Spell Traces
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 60_00, 140, 350))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 40_00, 140, 350))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 30_00, 140, 350))

        // Rebirth Flame
        add(DropInfo(ItemConstants.REBIRTH_FLAME_110, 60_00))
        add(DropInfo(ItemConstants.REBIRTH_FLAME_120, 30_00))

        // Chaos Scroll
        add(DropInfo(ItemConstants.MIRACULOUS_CHAOS_SCROLL_60, 10_00))

        addAll(MechEvanAdditionLootConstants.MECH_PURE_GOLD_ADDITION_LOOT)
        addAll(MechEvanAdditionLootConstants.EVAN_GOLD_ADDITION_LOOT)
    }

    /**
     * Tier Grey 5
     * <p>
     * Boss:
     * - Horntail (Normal)
     * - Von Leon (Easy)
     * - Arkarium (Easy)
     * - Julieta (Normal)
     * - Gollux (Normal)
     */
    @JvmField
    val TIER_5_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
        // Potions & Junk
        addAll(PotionsLootConstants.POTIONS_LOOT)

        // Crusader Coins
        add(DropInfo(ItemConstants.CRUSADER_COIN, 70_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 70_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 70_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 20_00, 2, 4))
        add(DropInfo(ItemConstants.CRUSADER_COIN, 10_00, 2, 3))

        // Medal of Honor
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 60_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 60_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 60_00))
        add(DropInfo(ItemConstants.BOSS_MEDAL_OF_HONOR, 30_00))

        // Spell Traces
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 60_00, 300, 350))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 40_00, 300, 350))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 30_00, 300, 350))
        add(DropInfo(ItemConstants.SPELL_TRACE_ID, 20_00, 300, 350))

        // Rebirth Flame
        add(DropInfo(ItemConstants.REBIRTH_FLAME_120, 60_00))
        add(DropInfo(ItemConstants.REBIRTH_FLAME_120, 10_00))

        // Chaos Scroll
        add(DropInfo(ItemConstants.MIRACULOUS_CHAOS_SCROLL_60, 12_00))

        addAll(MechEvanAdditionLootConstants.MECH_PURE_GOLD_ADDITION_LOOT)
        addAll(MechEvanAdditionLootConstants.EVAN_GOLD_ADDITION_LOOT)
    }

    /**
     * Tier Grey 6
     * <p>
     * Boss:
     * - OMNI-CLN
     * - Horntail (Chaos)
     * - Pink Bean (Normal)
     * - Von Leon (Normal)
     */
    @JvmField
    val TIER_6_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
    }

    /**
     * Tier Grey 7
     * <p>
     * Boss:
     * - Von Leon (Hard)
     * - Arkarium (Normal)
     * - Magnus (Normal)
     * - Papulatus (Normal)
     * - Ranmaru (Hard)
     */
    @JvmField
    val TIER_7_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
    }

    /**
     * Tier Grey 8
     * <p>
     * Boss:
     */
    @JvmField
    val TIER_8_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
    }

    /**
     * Tier Grey 9
     * <p>
     * Boss:
     */
    @JvmField
    val TIER_9_LOOT: MutableList<DropInfo> = ArrayList<DropInfo>().apply {
    }
}
