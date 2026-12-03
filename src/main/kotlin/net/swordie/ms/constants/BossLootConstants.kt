package net.swordie.ms.constants

import net.swordie.ms.client.character.ExceptionalEnchantModule
import net.swordie.ms.enums.BossCooldown
import net.swordie.ms.life.drop.DropInfo
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.util.container.Tuple
import net.swordie.ms.world.HeroicEconomy
import net.swordie.ms.world.WorldType
import java.util.HashMap
import java.util.HashSet
import java.util.LinkedHashMap
import java.util.function.Supplier

/**
 * What a boss drops besides its own table: Akechi's wolf weapons, the Intense Power Crystals and their prices, and the
 * rows and price periods of the Soul Crystal window.
 *
 * The crystal tables are this server's Interactive prices; the v271 table is the one GMS lists in its shop, names first,
 * and [getPowerCrystalSellPrice] applies a world's top price and Heroic factor on top of it.
 */
object BossLootConstants {

    // v232 "of the Wolf" weapons: the wiki's newer "Lupine" names refer to the same set.
    // Only weapons present in this client version are included (no later-job weapons).
    private val AKECHI_WOLF_WEAPONS: IntArray = intArrayOf(
            1212134, 1213038, 1214034, 1222127, 1232127, 1242150,
            1242151, 1252115, 1262057, 1272047, 1282047, 1292042,
            1302364, 1312219, 1322271, 1332294, 1342112, 1362154,
            1372242, 1382279, 1402274, 1412194, 1422204, 1432232,
            1442290, 1452273, 1462257, 1472280, 1482237, 1492251,
            1522157, 1532163, 1542136, 1254044, 1582050, 1592041
    )

    /**
     * Chaos Horntail's loot is listed under 8810122 (the id GMS spawns and the boss list uses); 8810118, its old
     * spawn id, still maps there.
     */
    @JvmStatic
    fun lootId(templateId: Int): Int {
        if (templateId == BossConstants.AKECHI_SWORD) {
            return BossConstants.AKECHI
        }
        return if (templateId == 8810118) BossConstants.HORNTAIL_HARD else templateId
    }

    @JvmStatic
    fun getLootPoolByTemplateId(templateId: Int): MutableList<DropInfo> {
        if (lootId(templateId) == BossConstants.AKECHI) {
            // DropInfo's quantity bounds are inclusive, so this produces 1 to 4 marks.
            val loot = ArrayList<DropInfo>()
            loot.add(DropInfo(4310295, 10000, 1, 4))
            for (weaponId in AKECHI_WOLF_WEAPONS) {
                // No drop odds are known; use the Ranmaru weapon base chance. The normal class filter, drop rate and boss
                // equipment boost still apply in Mob.
                loot.add(DropInfo(weaponId, 300))
            }
            return loot
        }
        // bosses drop their own table (mob_drops) and crystals only; this adds the few drops kept in code
        val pool = ArrayList<DropInfo>()
        val hammer = ExceptionalEnchantModule.hammerDrop(templateId)
        if (hammer != null) {
            pool.add(hammer)
        }
        return pool
    }

    /**
     * [getLootPoolByTemplateId] plus what depends on the mode's map: both Black Mage modes end on the same Genesis
     * Crux, so Extreme's extras (belt hammer, Dense Sol Erda Energy) go by the field.
     */
    @JvmStatic
    fun getLootPoolByTemplateId(templateId: Int, fieldId: Int): MutableList<DropInfo> {
        var pool = getLootPoolByTemplateId(templateId)
        if (templateId == BossConstants.BLACK_MAGE_GENESIS_CRUX && BossConstants.getBlackMageMode(fieldId) == 1) {
            pool = ArrayList(pool)
            pool.add(DropInfo(ExceptionalEnchantModule.BELT_HAMMER, ExceptionalEnchantModule.HAMMER_DROP_CHANCE))
            pool.add(DropInfo(2636422, 10000)) // Dense Sol Erda Energy
        }
        return pool
    }

    //MOB ID, <UI NAME, UI ICON>
    private val PowerCrystalTemplateIdOverrideForUI: Map<Int, Tuple<Int, Int>> = mapOf(
            BossConstants.CRIMSON_QUEEN_NORMAL_BOX to Tuple(BossConstants.NORMAL_CRIMSON_QUEEN_SIMMERING, BossConstants.NORMAL_CRIMSON_QUEEN_SIMMERING),
            BossConstants.PIERRE_NORMAL_BOX to Tuple(BossConstants.PIERRE_NORMAL_PURPLE, BossConstants.PIERRE_NORMAL_PURPLE),
            BossConstants.CRIMSON_QUEEN_CHAOS_BOX to Tuple(BossConstants.CHAOS_CRIMSON_QUEEN_SIMMERING, BossConstants.CHAOS_CRIMSON_QUEEN_SIMMERING),
            BossConstants.PIERRE_CHAOS_BOX to Tuple(BossConstants.PIERRE_CHAOS_PURPLE, BossConstants.PIERRE_CHAOS_PURPLE),
            BossConstants.JULIETA_BOX to Tuple(9402270, 9402270),
            BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL to Tuple(9210052, 8880700),
            BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_CHEST to Tuple(9210052, 8880700),
            BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS to Tuple(9210051, 8880711),
            BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST to Tuple(9210051, 8880711),
            BossConstants.CHOSEN_SEREN_TREASURE_CHEST to Tuple(9210050, 8880600),
            BossConstants.serenMob(0, BossConstants.SEREN_TREASURE_CHEST) to Tuple(9210054, 8880630),
            BossConstants.serenMob(1, BossConstants.SEREN_TREASURE_CHEST) to Tuple(9210050, 8880600),
            BossConstants.serenMob(2, BossConstants.SEREN_TREASURE_CHEST) to Tuple(9210058, 8880650),
            BossConstants.KALOS_CHEST[0] to Tuple(9210060, BossConstants.KALOS_P1[0]),
            BossConstants.KALOS_CHEST[1] to Tuple(9210056, BossConstants.KALOS_P1[1]),
            BossConstants.KALOS_CHEST[2] to Tuple(9210061, BossConstants.KALOS_P1[2]),
            BossConstants.KALOS_CHEST[3] to Tuple(9210062, BossConstants.KALOS_P1[3]),
            BossConstants.KALING_BASE[0] + BossConstants.KALING_CHEST to Tuple(9210063, 8880907),
            BossConstants.KALING_BASE[1] + BossConstants.KALING_CHEST to Tuple(9210059, 8880837),
            BossConstants.KALING_BASE[2] + BossConstants.KALING_CHEST to Tuple(9210064, 8880937),
            BossConstants.KALING_BASE[3] + BossConstants.KALING_CHEST to Tuple(9210065, 8880967),
            BossConstants.ADVERSARY_BASE[0] + 15 to Tuple(9210071, BossConstants.ADVERSARY_BASE[0] + 10),
            BossConstants.ADVERSARY_BASE[1] + 15 to Tuple(9210072, BossConstants.ADVERSARY_BASE[1] + 10),
            BossConstants.ADVERSARY_BASE[2] + 15 to Tuple(9210073, BossConstants.ADVERSARY_BASE[2] + 10),
            BossConstants.ADVERSARY_BASE[3] + 15 to Tuple(9210074, BossConstants.ADVERSARY_BASE[3] + 10),
            BossConstants.LIMBO_BASE[0] + 34 to Tuple(9210067, BossConstants.LIMBO_BASE[0] + 32),
            BossConstants.LIMBO_BASE[1] + 34 to Tuple(9210068, BossConstants.LIMBO_BASE[1] + 32),
            BossConstants.BALDRIX_BASE[0] + 24 to Tuple(9210069, BossConstants.BALDRIX_BASE[0] + 21),
            BossConstants.BALDRIX_BASE[1] + 24 to Tuple(9210070, BossConstants.BALDRIX_BASE[1] + 21),
            BossConstants.LUCID_REWARD_BOX_EASY to Tuple(9210048, 8880142),
            BossConstants.WILL_MIRROR[0] to Tuple(9210053, BossConstants.EASY_REAL_WILL_P1),
            BossConstants.WILL_MIRROR[1] to Tuple(9210038, BossConstants.REAL_WILL_P1),
            BossConstants.DARKNELL_HARD to Tuple(9210047, 8645066),
            BossConstants.GLOOM_CHAOS to Tuple(9210046, 8644655),
            BossConstants.DARKNELL_NORMAL to Tuple(9210043, 8645009),
            BossConstants.GLOOM to Tuple(9210042, 8644650),
            BossConstants.GENESIS_CRUX to Tuple(9210041, 8880502),
            BossConstants.VERUS_HILLA to Tuple(9210040, 8880410),
            BossConstants.VERUS_HILLA_HARD to Tuple(9210040, 8880410),
            BossConstants.EASY_ZAKUM_BODY to Tuple(9210000, 8800022),
            BossConstants.NORMAL_ZAKUM_BODY to Tuple(9210001, 8800002),
            BossConstants.EASY_MAGNUS_TEMPLATE to Tuple(9210003, 8880010),
            BossConstants.NORMAL_MAGNUS_TEMPLATE to Tuple(9210004, 8880002),
            BossConstants.HARD_MAGNUS_TEMPLATE to Tuple(9210005, 8880000),
            BossConstants.HILLA_NORMAL to Tuple(9210006, 8870000),
            BossConstants.HILLA_HARD to Tuple(9210007, 8870100),
            BossConstants.VON_LEON_EASY to Tuple(9210017, 8840007),
            BossConstants.VON_LEON_NORMAL to Tuple(9210018, 8840000),
            BossConstants.VON_LEON_HARD to Tuple(9210019, 8840014),
            BossConstants.HORNTAIL_NORMAL to Tuple(9210021, 8810018),
            BossConstants.ARKARIUM_EASY to Tuple(9210023, 8860005),
            BossConstants.ARKARIUM_NORMAL to Tuple(9210024, 8860000),
            BossConstants.CYGNUS_NORMAL to Tuple(9210028, 8850011),
            BossConstants.LOTUS_HARD_P3 to Tuple(9210030, 8950001),
            BossConstants.lotusV265Core(0) to Tuple(9210029, 8950101),
            BossConstants.lotusV265Core(1) to Tuple(9210030, 8950001),
            BossConstants.lotusV265Core(2) to Tuple(9210066, 8881200),
            8950111 to Tuple(9210031, 8880110),
            8950112 to Tuple(9210032, 8880100),
            BossConstants.LUCID_REWARD_BOX_NORMAL to Tuple(9210033, 8880140),
            BossConstants.LUCID_REWARD_BOX_HARD to Tuple(9210034, 8880141),
            BossConstants.PAPULATUS_EASY_P2 to Tuple(9210035, 8500002),
            BossConstants.PAPULATUS_NORMAL_P2 to Tuple(9210036, 8500012),
            BossConstants.PAPULATUS_CHAOS_P2 to Tuple(9210037, 8500022),
            BossConstants.WILL_MIRROR[2] to Tuple(9210039, 8880300)
    )

    //MOB ID, MESO AMOUNT
    private val PowerCrystalMesoByTemplateId: Map<Int, Long> = mapOf(
            BossConstants.EASY_ZAKUM_BODY to 200_000L,
            BossConstants.NORMAL_ZAKUM_BODY to 612_500L,
            BossConstants.PAPULATUS_EASY_P2 to 684_500L,
            BossConstants.EASY_MAGNUS_TEMPLATE to 722_000L,
            9400300 to 722_000L,
            BossConstants.HILLA_NORMAL to 800_000L,
            BossConstants.RANMARU_NORMAL_BODY to 840_500L,
            BossConstants.HORNTAIL_EASY to 882_000L,
            BossConstants.GIGATOAD to 882_000L,
            BossConstants.PIERRE_NORMAL_BOX to 968_000L,
            BossConstants.VON_BON_NORMAL to 968_000L,
            BossConstants.CRIMSON_QUEEN_NORMAL_BOX to 968_000L,
            BossConstants.VELLUM_NORMAL to 968_000L,
            BossConstants.HORNTAIL_NORMAL to 1_012_500L,
            BossConstants.VON_LEON_EASY to 1_058_000L,
            BossConstants.ARKARIUM_EASY to 1_152_000L,
            BossConstants.FRENZIED_GIGATOAD to 1_153_000L,
            BossConstants.JULIETA_BOX to 1_200_000L,
            BossConstants.OMNI_CLN to 1_250_000L,
            BossConstants.HORNTAIL_HARD to 1_352_000L,
            BossConstants.PINK_BEAN_P2 to 1_404_500L,
            BossConstants.VON_LEON_NORMAL to 1_458_000L,
            BossConstants.VON_LEON_HARD to 1_960_000L,
            BossConstants.ARKARIUM_NORMAL to 2_016_400L,
            BossConstants.NORMAL_MAGNUS_TEMPLATE to 2_073_600L,
            BossConstants.PAPULATUS_NORMAL_P2 to 2_131_600L,
            BossConstants.RANMARU_HARD_BODY_5 to 2_664_500L,
            BossConstants.HILLA_HARD to 2_250_000L,
            BossConstants.CHAOS_PINK_BEAN_P2 to 2_560_000L,
            BossConstants.CYGNUS_NORMAL to 2_890_000L,
            BossConstants.HARD_ZAKUM_BODY to 16_200_000L,
            BossConstants.PIERRE_CHAOS_BOX to 16_200_000L,
            BossConstants.VON_BON_CHAOS to 16_200_000L,
            BossConstants.CRIMSON_QUEEN_CHAOS_BOX to 16_200_000L,
            BossConstants.PRINCESS_NO to 16_200_000L,
            BossConstants.HARD_MAGNUS_TEMPLATE to 19_012_500L,
            BossConstants.VELLUM_CHAOS to 21_012_500L,
            BossConstants.PAPULATUS_CHAOS_P2 to 16_200_000L,
            BossConstants.AKECHI to 28_800_000L,
            BossConstants.LOTUS_P3 to 32_512_500L,
            BossConstants.lotusV265Core(0) to 32_512_500L,
            8950111 to 33_800_000L,
            8950112 to 70_312_500L,
            BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL to 34_322_000L,
            BossConstants.GUARDIAN_ANGEL_SLIME_NORMAL_CHEST to 34_322_000L,
            BossConstants.LUCID_REWARD_BOX_EASY to 35_112_500L,
            BossConstants.WILL_MIRROR[0] to 38_255_000L,
            BossConstants.LUCID_REWARD_BOX_NORMAL to 40_612_500L,
            BossConstants.LUCID_REWARD_BOX_HARD to 80_000_000L,
            BossConstants.WILL_MIRROR[1] to 46_512_500L,
            BossConstants.GLOOM to 49_612_500L,
            BossConstants.DARKNELL_NORMAL to 52_812_500L,
            BossConstants.LOTUS_HARD_P3 to 74_112_500L,
            BossConstants.lotusV265Core(1) to 74_112_500L,
            BossConstants.lotusV265Core(2) to 279_500_000L,
            BossConstants.WILL_MIRROR[2] to 88_200_000L,
            BossConstants.VERUS_HILLA to 89_520_000L,
            BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS to 90_312_500L,
            BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST to 90_312_500L,
            BossConstants.GLOOM_CHAOS to 92_450_000L,
            BossConstants.DARKNELL_HARD to 98_000_000L,
            BossConstants.VERUS_HILLA_HARD to 110_450_000L,
            BossConstants.CHOSEN_SEREN_TREASURE_CHEST to 151_250_000L,
            BossConstants.serenMob(0, BossConstants.SEREN_TREASURE_CHEST) to 133_687_500L,
            BossConstants.serenMob(1, BossConstants.SEREN_TREASURE_CHEST) to 151_250_000L,
            BossConstants.serenMob(2, BossConstants.SEREN_TREASURE_CHEST) to 847_000_000L,
            BossConstants.KALOS_CHEST[0] to 187_500_000L,
            BossConstants.KALOS_CHEST[1] to 260_000_000L,
            BossConstants.KALOS_CHEST[2] to 520_000_000L,
            BossConstants.KALOS_CHEST[3] to 1_040_000_000L,
            BossConstants.KALING_BASE[0] + BossConstants.KALING_CHEST to 206_250_000L,
            BossConstants.KALING_BASE[1] + BossConstants.KALING_CHEST to 301_300_000L,
            BossConstants.KALING_BASE[2] + BossConstants.KALING_CHEST to 598_000_000L,
            BossConstants.KALING_BASE[3] + BossConstants.KALING_CHEST to 1_205_200_000L,
            BossConstants.ADVERSARY_BASE[0] + 15 to 197_000_000L,
            BossConstants.ADVERSARY_BASE[1] + 15 to 273_000_000L,
            BossConstants.ADVERSARY_BASE[2] + 15 to 588_000_000L,
            BossConstants.ADVERSARY_BASE[3] + 15 to 1_176_000_000L,
            BossConstants.LIMBO_BASE[0] + 34 to 420_000_000L,
            BossConstants.LIMBO_BASE[1] + 34 to 749_000_000L,
            BossConstants.BALDRIX_BASE[0] + 24 to 560_000_000L,
            BossConstants.BALDRIX_BASE[1] + 24 to 840_000_000L,
            BossConstants.MALEFIC_BASE[0] + BossConstants.MALEFIC_CHEST to 600_000_000L,
            BossConstants.MALEFIC_BASE[1] + BossConstants.MALEFIC_CHEST to 950_000_000L,
            BossConstants.JUPITER_BASE[0] + BossConstants.JUPITER_CHEST to 760_000_000L,
            BossConstants.JUPITER_BASE[1] + BossConstants.JUPITER_CHEST to 1_200_000_000L,
            BossConstants.GENESIS_CRUX to 500_000_000L
    )

    /**
     * The price of a crystal by the boss id it carries (its UI id, e.g. 9210033 Normal Lucid), for crystals that were
     * made with a price of 0. 0 if unknown.
     */
    @JvmStatic
    fun getPowerCrystalMesoByCrystalBossId(crystalBossId: Int): Long {
        for ((_, value) in V271_CRYSTALS) { // GMS v271 names first
            if (value[0].toInt() == crystalBossId) {
                return value[2]
            }
        }
        for ((key, value) in PowerCrystalTemplateIdOverrideForUI) {
            if (value.left == crystalBossId) {
                return PowerCrystalMesoByTemplateId.getOrDefault(key, 0L)
            }
        }
        return PowerCrystalMesoByTemplateId.getOrDefault(lootId(crystalBossId), 0L)
    }

    /** Default of the top price setting: the most valuable crystal; the rest follow a square-root curve below it. */
    const val POWER_CRYSTAL_TOP_PRICE: Long = 50_000_000_000L
    private val POWER_CRYSTAL_TOP_BASE: Long = PowerCrystalMesoByTemplateId.values.maxOrNull() ?: 1L

    /**
     * The sell price of a crystal with this base price in a world: top price * sqrt(base / highest base).
     *
     * @param settings the settings of the world the crystal is sold in
     */
    @JvmStatic
    fun getPowerCrystalSellPrice(basePrice: Long, settings: FeatureValues): Long {
        if (basePrice <= 0) {
            return 0
        }
        val top = settings.getInt(ServerFeatures.Feature.CRYSTAL_TOP_PRICE) * 1_000_000L
        if (top <= 0) {
            return basePrice // the table's own price
        }
        val price = top * Math.sqrt(basePrice.toDouble() / POWER_CRYSTAL_TOP_BASE)
        return Math.min(top, Math.round(price))
    }

    /**
     * The existing tables/store metadata hold the price paid on this server's Interactive world.
     * Neither crystalFor nor getPowerCrystalSellPrice(long, FeatureValues) applies a Heroic factor.
     * GMS v233 establishes 5x (Nexon news/update/4803); retain custom top-price scaling first.
     *
     * @param settings the settings of the world the crystal is sold in
     */
    @JvmStatic
    fun getPowerCrystalSellPrice(type: WorldType, basePrice: Long, settings: FeatureValues): Long =
        HeroicEconomy.crystalPrice(type, getPowerCrystalSellPrice(basePrice, settings),
            settings.getInt(ServerFeatures.Feature.HEROIC_CRYSTAL_MULTIPLIER))

    // GMS v271 crystal shop (SHOP_COLLECTOR_INIT,
    // current period from 2024-12-05): crystal name id, icon and price where the tables above differ (prices raised in the
    // 2024-12 rebalance; GMS names every crystal by its own 92100xx/96011xx id). Keys are the dropping monsters.
    private val V271_CRYSTALS: Map<Int, LongArray> = mapOf(
            crystal(8500022, 9210037, 8500022, 26_450_000L),
            crystal(8644650, 9210042, 8644650, 59_535_000L),
            crystal(8645009, 9210043, 8645009, 63_375_000L),
            crystal(8645066, 9210047, 8645066, 133_584_000L),
            crystal(8880156, 9210048, 8880142, 47_401_875L),
            crystal(8880167, 9210033, 8880140, 50_765_625L),
            crystal(8880177, 9210034, 8880141, 100_800_000L),
            crystal(8880450, 9210055, 8880450, 116_376_000L),
            crystal(8880410, 9210040, 8880410, 152_421_000L),
            crystal(8880518, 9210041, 8880502, 900_000_000L),
            crystal(8880614, 9210050, 8880600, 219_312_500L),
            crystal(8880615, 9210050, 8880600, 219_312_500L),
            crystal(8880644, 9210054, 8880630, 177_804_375L),
            crystal(8880725, 9210051, 8880711, 120_115_625L),
            crystal(8880726, 9210052, 8880700, 46_334_700L),
            crystal(9210051, 9210051, 8880711, 120_115_625L),
            crystal(9210052, 9210052, 8880700, 46_334_700L),
            crystal(8881153, 9210030, 8881150, 88_935_000L),
            crystal(8950102, 9210030, 8881150, 88_935_000L),
            crystal(8950112, 9210032, 8880100, 84_375_000L),
            crystal(8950113, 9210053, 8880360, 49_348_950L),
            crystal(8950114, 9210038, 8880340, 55_815_000L),
            crystal(8950115, 9210039, 8880300, 124_362_000L),
            crystal(9210046, 9210046, 8644655, 112_789_000L),
            crystal(8881904, 9210075, 8881900, 290_400_000L),
            crystal(8881954, 9210076, 8881900, 798_000_000L),
            crystal(8882013, 9210077, 8882000, 593_000_000L),
            crystal(8882063, 9210078, 8882000, 1_190_600_000L),
            crystal(9421581, 9601188, 9421589, 840_500L),
            crystal(9421589, 9601189, 9421589, 2_664_500L),
            crystal(8800102, 9210002, 8800102, 16_200_000L),
            crystal(8810122, 9210022, 8810122, 1_352_000L),
            crystal(8810214, 9210020, 8810214, 882_000L),
            crystal(8820001, 9210025, 8820001, 1_404_500L),
            crystal(8820212, 9210026, 8820212, 2_560_000L),
            crystal(8880200, 9210008, 8880200, 1_250_000L),
            crystal(8900003, 9210010, 8900000, 16_200_000L),
            crystal(8900103, 9210009, 8900100, 968_000L),
            crystal(8910000, 9210012, 8910000, 16_200_000L),
            crystal(8910100, 9210011, 8910100, 968_000L),
            crystal(8920006, 9210014, 8920000, 16_200_000L),
            crystal(8920106, 9210013, 8920100, 968_000L),
            crystal(8930000, 9210016, 8930000, 21_012_500L),
            crystal(8930100, 9210015, 8930100, 968_000L),
            crystal(9450022, 9601190, 9450022, 16_200_000L),
            crystal(9601623, 9601635, 9601623, 28_800_000L),
            crystal(8881103, 9210029, 8881100, 32_512_500L),
            crystal(8880915, 9210063, 8880845, 206_250_000L),
            crystal(8881624, 9210069, 8881601, 560_000_000L),
            crystal(8881805, 9210074, 8881710, 1_176_000_000L),
            crystal(8881058, 9210062, 8880802, 1_040_000_000L),
            crystal(8881775, 9210073, 8881710, 588_000_000L),
            crystal(8881038, 9210061, 8880802, 520_000_000L),
            crystal(8881384, 9210068, 8881320, 749_000_000L),
            crystal(8881745, 9210072, 8881710, 273_000_000L),
            crystal(8880845, 9210059, 8880845, 301_300_000L),
            crystal(8881018, 9210060, 8880802, 187_500_000L),
            crystal(8880808, 9210056, 8880802, 260_000_000L),
            crystal(8881334, 9210067, 8881320, 420_000_000L),
            crystal(8880975, 9210065, 8880845, 1_205_200_000L),
            crystal(8881674, 9210070, 8881601, 840_000_000L),
            crystal(8880945, 9210064, 8880845, 598_000_000L),
            crystal(8880532, 9210057, 8880532, 3_600_000_000L),
    )

    /** Extreme Black Mage (the Genesis Crux of the Extreme map): GMS's own crystal. */
    const val BLACK_MAGE_EXTREME_CRYSTAL: Int = 9210057
    const val BLACK_MAGE_EXTREME_ICON: Int = 8880532
    const val BLACK_MAGE_EXTREME_PRICE: Long = 3_600_000_000L

    private fun crystal(key: Int, name: Int, icon: Int, price: Long): Pair<Int, LongArray> =
        key to longArrayOf(name.toLong(), icon.toLong(), price)

    // weekly-content crystal droppers that aren't a BossCooldown's own monster (reward boxes, chests, Damien's swords, ...)
    private val WEEKLY_CRYSTAL_EXTRA: Set<Int> = setOf(8880518, 8880615, 8950111, 8950112,
        9210046, 9210051, 9210052, 9450022)

    /**
     * GMS v271: a weekly (or monthly) boss drops the weekly Intense Power Crystal (4001928), a daily one the daily
     * crystal (4001886), as on GMS.
     */
    @JvmStatic
    fun isWeeklyCrystal(templateId: Int): Boolean {
        val id = lootId(templateId)
        if (WEEKLY_CRYSTAL_EXTRA.contains(id)) {
            return true
        }
        val bc = BossCooldown.byTemplateId(id)
        return bc != null && bc.getLimit() != BossCooldown.Limit.DAILY
    }

    /** The crystal's name id and price for a monster on a map (Extreme Black Mage has its own). */
    @JvmStatic
    fun crystalFor(templateId: Int, fieldId: Int): LongArray {
        if (templateId == BossConstants.GENESIS_CRUX && BossConstants.getBlackMageMode(fieldId) == 1) {
            return longArrayOf(BLACK_MAGE_EXTREME_CRYSTAL.toLong(), BLACK_MAGE_EXTREME_ICON.toLong(), BLACK_MAGE_EXTREME_PRICE)
        }
        val id = lootId(templateId)
        val ui = getPowerCrystalTemplateIdOverrideForUI(id)
        return longArrayOf((ui?.left ?: id).toLong(), (ui?.right ?: id).toLong(),
            getPowerCrystalMesoByTemplateId(templateId))
    }

    @JvmStatic
    fun getPowerCrystalMesoByTemplateId(templateId: Int): Long {
        val v271 = V271_CRYSTALS[lootId(templateId)]
        if (v271 != null) {
            return v271[2]
        }
        return PowerCrystalMesoByTemplateId.getOrDefault(lootId(templateId), 0L)
    }

    @JvmStatic
    fun getPowerCrystalTemplateIdOverrideForUI(mapEntry: Int): Tuple<Int, Int>? {
        val v271 = V271_CRYSTALS[mapEntry]
        if (v271 != null) {
            return Tuple(v271[0].toInt(), v271[1].toInt())
        }
        return PowerCrystalTemplateIdOverrideForUI[mapEntry]
    }

    @JvmStatic
    fun getPowerCrystalMesos(): MutableList<Map.Entry<Int, Long>> {
        val list = ArrayList<Map.Entry<Int, Long>>()
        for (e in PowerCrystalMesoByTemplateId.entries) {
            list.add(java.util.Map.entry(e.key, getPowerCrystalMesoByTemplateId(e.key)))
        }
        list.add(java.util.Map.entry(BLACK_MAGE_EXTREME_ICON, BLACK_MAGE_EXTREME_PRICE)) // GMS lists it as its own crystal
        return list
    }

    /** What the Soul Crystal window adds to its listed (Interactive) prices in this world, in percent. */
    @JvmStatic
    fun getPowerCrystalPricePercent(type: WorldType, settings: FeatureValues): Int =
        HeroicEconomy.crystalPricePercent(type, settings.getInt(ServerFeatures.Feature.HEROIC_CRYSTAL_MULTIPLIER))

    /** A row of the Soul Crystal price window: the crystal's name id, the monster whose icon it shows, its price. */
    data class ShopCrystal(val crystal: Int, val icon: Int, val price: Long)

    private val SHOP_CRYSTALS: Supplier<List<IntArray>> = DataTable.cached("power-crystal-shop") { t: DataTable ->
        val rows = ArrayList<IntArray>()
        for (r in t.rows()) {
            rows.add(intArrayOf(r.i("crystal"), r.i("icon")))
        }
        java.util.List.copyOf(rows)
    }

    /**
     * The rows of the Soul Crystal price window as GMS v272 lists them (power-crystal-shop.tsv): each crystal once, in
     * GMS order, priced as a sale of it pays.
     */
    @JvmStatic
    fun getPowerCrystalShopRows(): MutableList<ShopCrystal> {
        val rows = ArrayList<ShopCrystal>()
        for (r in SHOP_CRYSTALS.get()) {
            rows.add(ShopCrystal(r[0], r[1], getPowerCrystalMesoByCrystalBossId(r[0])))
        }
        return rows
    }

    /** A price period of the Soul Crystal window: client FILETIMEs and the rows it prices crystals obtained in it by. */
    data class ShopPeriod(val start: Long, val end: Long, val rows: List<ShopCrystal>)

    /** The end GMS v272 gives the current period. */
    private const val CURRENT_PERIOD_END: Long = 150842304000000000L

    private val EARLIER_SHOP_PERIODS: Supplier<List<ShopPeriod>> = DataTable.cached("power-crystal-periods") { t: DataTable ->
        val rows = LinkedHashMap<Long, MutableList<ShopCrystal>>()
        val ends = HashMap<Long, Long>()
        for (r in t.rows()) {
            val start = r.l("start")
            ends[start] = r.l("end")
            rows.computeIfAbsent(start) { ArrayList() }.add(ShopCrystal(r.i("crystal"), r.i("icon"), r.l("price")))
        }
        val periods = ArrayList<ShopPeriod>()
        rows.forEach { (start, list) -> periods.add(ShopPeriod(start, ends.getValue(start), java.util.List.copyOf(list))) }
        java.util.List.copyOf(periods)
    }

    /**
     * The Soul Crystal window's price periods as GMS v272 sends them, oldest first: the earlier ones
     * (power-crystal-periods.tsv) and the current one, which starts where the last earlier one ends.
     */
    @JvmStatic
    fun getPowerCrystalShopPeriods(): MutableList<ShopPeriod> {
        val earlier = EARLIER_SHOP_PERIODS.get()
        val periods = ArrayList(earlier)
        val currentStart = if (earlier.isEmpty()) 0L else earlier[earlier.size - 1].end
        periods.add(ShopPeriod(currentStart, CURRENT_PERIOD_END, getPowerCrystalShopRows()))
        return periods
    }

    @JvmStatic
    fun isDropPowerCrystal(templateId: Int): Boolean = PowerCrystalMesoByTemplateId.containsKey(lootId(templateId))

    /** Bosses that still price held crystals but no longer drop a new one (retired-crystal-bosses.tsv). */
    private val RETIRED_CRYSTAL_BOSSES: Supplier<Set<Int>> = DataTable.cached("retired-crystal-bosses") { t: DataTable ->
        val ids = HashSet<Int>()
        for (r in t.rows()) {
            ids.add(r.i("mob"))
        }
        ids
    }

    @JvmStatic
    fun dropsNewCrystal(templateId: Int): Boolean =
        isDropPowerCrystal(templateId) && !RETIRED_CRYSTAL_BOSSES.get().contains(lootId(templateId))
}
