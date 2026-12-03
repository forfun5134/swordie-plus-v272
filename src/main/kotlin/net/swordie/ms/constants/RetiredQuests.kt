package net.swordie.ms.constants

/**
 * Quests v265 blocks in its data and replaces with a newer questline, and quests the v265 data can no longer run at
 * all ([isUnreachable]). Neither can be started; scripts that force-complete one still can. Other blocked quests are
 * not listed and stay as they were (hidden from the quest log, still startable).
 */
object RetiredQuests {

    /** {first, last} id ranges, by questline. */
    private val RANGES: Array<IntArray> = arrayOf(
        // Explorer start, story and 2nd/3rd job choice, Dual Blade start -> Maple Island 36301-36307, Explorer
        // story 36308-36337; 1401-1405 follow 36307 (no 1400); 2nd job 1410/1414/1418/1421/1424/1427 and 3rd job
        // 1430/1434/1438/1441/1444 are single quests (the per-branch 1411-1448 are gone); Dual Blade starts at
        // 2604 after 36307
        intArrayOf(1411, 1413),
        intArrayOf(1415, 1417),
        intArrayOf(1419, 1420),
        intArrayOf(1422, 1423),
        intArrayOf(1425, 1426),
        intArrayOf(1428, 1428),
        intArrayOf(1431, 1433),
        intArrayOf(1435, 1437),
        intArrayOf(1439, 1440),
        intArrayOf(1442, 1443),
        intArrayOf(1445, 1448),
        intArrayOf(2618, 2620),
        intArrayOf(2624, 2626),
        intArrayOf(2630, 2631),
        intArrayOf(2637, 2637),
        intArrayOf(2646, 2646),
        intArrayOf(2680, 2683),
        intArrayOf(32240, 32323),
        intArrayOf(32325, 32359),
        intArrayOf(35940, 35940),
        // 5th Job: Preparing for Power -> 1460 -> 1461 directly
        intArrayOf(1481, 1481),
        // Orbis / El Nath old side quests -> Orbis remade: 3270-3284, Aqua Road 3285-3292
        intArrayOf(1531, 1534),
        intArrayOf(3038, 3038),
        intArrayOf(3043, 3043),
        intArrayOf(3045, 3046),
        intArrayOf(3049, 3049),
        intArrayOf(3059, 3059),
        intArrayOf(3079, 3079),
        intArrayOf(3097, 3098),
        intArrayOf(3100, 3100),
        intArrayOf(3158, 3158),
        // Shade start and story -> 38161-38263 (Curse Your Human Legs 38161 ... Forgotten Hero 38263)
        intArrayOf(1542, 1542),
        intArrayOf(38030, 38058),
        intArrayOf(38060, 38077),
        intArrayOf(38080, 38081),
        intArrayOf(38901, 38902),
        intArrayOf(38904, 38904),
        intArrayOf(38996, 38998),
        // Silent Crusade -> [Silent Crusade] 20964-36658
        intArrayOf(1607, 1608),
        intArrayOf(1619, 1639),
        intArrayOf(1653, 1675),
        // Silent Crusade orientation -> [Silent Crusade] 20964-36658
        intArrayOf(1618, 1618),
        // Orbis in Danger -> 3277-3280
        intArrayOf(3086, 3088),
        // Lion King's Castle -> [Lion King's Castle] 1550-1568 (boss window now asks 1562 or 3170)
        intArrayOf(3138, 3141),
        intArrayOf(3143, 3145),
        intArrayOf(3147, 3147),
        intArrayOf(3165, 3178),
        // Lion King's Castle -> 1550-1568
        intArrayOf(3157, 3157),
        intArrayOf(3181, 3182),
        // Single quests with a same-name replacement -> same name, new id
        intArrayOf(15149, 15149),
        // Legion dailies -> [Legion] Weekly Dragon Extermination 503281 (16015 PC Cafe kept)
        intArrayOf(16011, 16012),
        // Mihile start / Cygnus side -> Mihile 36601-36646
        intArrayOf(20321, 20321),
        intArrayOf(20410, 20410),
        intArrayOf(20412, 20412),
        intArrayOf(20802, 20807),
        intArrayOf(20809, 20809),
        // Alliance / Empress's Council -> same names 1525, 36516-36523, 23194
        intArrayOf(20735, 20742),
        intArrayOf(23146, 23146),
        // Cygnus Knights start and story -> 36451-36467 (Ereve start), 36468-36537 [Cygnus Knights], job trials
        // 36506-36511/36523
        intArrayOf(20751, 20758),
        intArrayOf(20880, 20882),
        intArrayOf(20890, 20893),
        intArrayOf(20900, 20907),
        intArrayOf(20912, 20914),
        intArrayOf(20920, 20945),
        intArrayOf(20950, 20953),
        intArrayOf(20955, 20956),
        // Mihile: training -> Mihile 36601-36646 (36604-36606 same names)
        intArrayOf(20770, 20777),
        // Mihile: Chromile -> Mihile 36601-36646
        intArrayOf(20778, 20794),
        // Mihile: new ally -> Mihile 36601-36646
        intArrayOf(20795, 20801),
        // Cygnus missions -> [Cygnus Knights] 36468-36537
        intArrayOf(20946, 20947),
        // Aran start and story -> 36901-36966 (Rien start 36901-36908, Victoria 36910+, job advancements
        // 36961-36966)
        intArrayOf(21200, 21202),
        intArrayOf(21300, 21303),
        intArrayOf(21400, 21401),
        intArrayOf(21700, 21700),
        intArrayOf(21705, 21758),
        intArrayOf(21766, 21767),
        // [Alliance] -> 1524/1525, 23194
        intArrayOf(23147, 23147),
        intArrayOf(38078, 38078),
        // Edelstein (Resistance) side -> 23180-23198 (same names)
        intArrayOf(23925, 23927),
        intArrayOf(23938, 23938),
        intArrayOf(23942, 23943),
        // Edelstein side -> 23186-23198 (same names)
        intArrayOf(23947, 23948),
        intArrayOf(23950, 23950),
        intArrayOf(23953, 23953),
        // [Verne Mine] -> 23187/23188 and [Verne Mine] 2433-23195
        intArrayOf(23949, 23949),
        intArrayOf(23951, 23952),
        // Kaiser story -> 25790, 36750-36753
        intArrayOf(25737, 25738),
        intArrayOf(25743, 25743),
        intArrayOf(25746, 25748),
        intArrayOf(25756, 25756),
        intArrayOf(25763, 25765),
        intArrayOf(25779, 25781),
        // Angelic Buster start and story -> 25920, 36721-36754
        intArrayOf(25825, 25829),
        intArrayOf(25835, 25837),
        intArrayOf(25839, 25880),
        intArrayOf(25882, 25886),
        intArrayOf(25891, 25892),
        intArrayOf(25895, 25898),
        intArrayOf(25902, 25903),
        // Hella is Missing -> 3270-3281 (same names)
        intArrayOf(31026, 31034),
        // Ellin Forest -> [Ellin Forest] 36341-36367
        intArrayOf(31200, 31229),
        // Heliseum / Pantheon story -> [Heliseum] 36690-38860 (boss window: Magnus asks 38858 [Heliseum] The Final
        // Battle, or the old set)
        intArrayOf(31400, 31445),
        intArrayOf(31447, 31447),
        intArrayOf(31450, 31457),
        intArrayOf(31459, 31515),
        intArrayOf(31517, 31521),
        intArrayOf(31523, 31526),
        intArrayOf(31528, 31538),
        intArrayOf(31580, 31584),
        intArrayOf(31600, 31601),
        intArrayOf(31603, 31617),
        intArrayOf(31619, 31621),
        intArrayOf(31623, 31630),
        intArrayOf(31637, 31637),
        intArrayOf(31643, 31643),
        intArrayOf(31645, 31651),
        intArrayOf(31653, 31653),
        intArrayOf(31655, 31662),
        intArrayOf(31664, 31668),
        intArrayOf(31670, 31674),
        intArrayOf(31677, 31677),
        intArrayOf(31679, 31683),
        intArrayOf(31686, 31686),
        intArrayOf(31800, 31802),
        intArrayOf(31804, 31806),
        intArrayOf(31808, 31816),
        intArrayOf(31818, 31821),
        intArrayOf(31823, 31830),
        intArrayOf(31832, 31833),
        intArrayOf(31852, 31852),
        intArrayOf(34703, 34736),
        intArrayOf(36253, 36253),
        intArrayOf(39441, 39441),
        intArrayOf(39686, 39686),
        // Vanishing Journey dailies -> 38450-38453
        intArrayOf(34128, 34150),
        intArrayOf(39055, 39063),
        // Vanishing Journey: Investigation Findings 3/4, Reverse City request -> 34173-34178, 34344, 34345 (the
        // Erda thread between regions)
        intArrayOf(34166, 34167),
        intArrayOf(39071, 39071),
        // Morass: Tana side story -> none as such: Esfera 37851 now follows Morass 34272 directly
        intArrayOf(34230, 34244),
        // Morass dailies -> 38466-38469
        intArrayOf(34275, 34296),
        // Lachelein: Dream Defender Ranking Gift -> none needed (Dream Defender ranking reworked)
        intArrayOf(34336, 34336),
        // Lachelein dailies -> 38458-38461
        intArrayOf(34377, 34378),
        intArrayOf(34381, 34394),
        // Esfera story -> 37851-37871
        intArrayOf(34561, 34586),
        // Esfera: Ollie's Message -> 37851-37871
        intArrayOf(34772, 34772),
        // Esfera dailies -> 38470-38473
        intArrayOf(34773, 34773),
        intArrayOf(34780, 34799),
        // Heliseum -> [Heliseum] 36690-38860
        intArrayOf(34967, 34967),
        intArrayOf(34971, 34971),
        // Tenebris (Moonbridge/Labyrinth/Limina) dailies -> 38474-38476
        intArrayOf(35550, 35551),
        intArrayOf(35560, 35565),
        intArrayOf(35570, 35583),
        intArrayOf(35590, 35594),
        // Moonbridge story (steps cut) -> the remaining Moonbridge quests
        // 35600/35601/35605/35607-35613/35615/35620/35628/35631/35632 relink
        intArrayOf(35602, 35604),
        intArrayOf(35606, 35606),
        intArrayOf(35614, 35614),
        intArrayOf(35616, 35619),
        intArrayOf(35621, 35627),
        intArrayOf(35629, 35630),
        // Labyrinth of Suffering story -> 36760-36772
        intArrayOf(35700, 35710),
        intArrayOf(35712, 35731),
        intArrayOf(35756, 35756),
        // Limina story -> 35841-35851
        intArrayOf(35800, 35814),
        intArrayOf(35817, 35817),
        // [The First] boss first-clear -> same names, new ids
        intArrayOf(36100, 36118),
        // Hotel Arcus dailies -> 19024-19027
        intArrayOf(38150, 38156),
        // Chu Chu dailies -> 38454-38457
        intArrayOf(39013, 39014),
        intArrayOf(39017, 39033),
        intArrayOf(39064, 39070),
        // Arcana dailies -> 38462-38465
        intArrayOf(39034, 39035),
        intArrayOf(39038, 39050),
        // Chu Chu: Master Lyck's Request -> 38454 Chu Chu daily
        intArrayOf(39072, 39072),
        // Cernium (Before) steps cut -> remaining Cernium chain
        intArrayOf(39802, 39802),
        intArrayOf(39812, 39812),
        // Cernium dailies -> 19020-19023
        intArrayOf(39819, 39825),
        // Cernium (After) steps cut -> remaining Cernium chain
        intArrayOf(39905, 39905),
        intArrayOf(39909, 39909),
        intArrayOf(39915, 39916),
        // Burning Cernium dailies -> 19020-19023 (Cernium)
        intArrayOf(39922, 39928),
    )

    /** Quests v265's data can no longer run: their NPCs, maps or monster is gone from the data, or the only quest
     * leading to them is. Built from the v265 export. */
    private val UNREACHABLE_RANGES: Array<IntArray> = arrayOf(
        // Arboren / Stump Town (Beast Tamer story): its NPCs stood only on maps v265 removed
        intArrayOf(59003, 59009),
        intArrayOf(59011, 59011),
        intArrayOf(59013, 59013),
        intArrayOf(59015, 59020),
        intArrayOf(59036, 59052),
        intArrayOf(59054, 59056),
        intArrayOf(59061, 59061),
        intArrayOf(59063, 59070),
        intArrayOf(59072, 59079),
        intArrayOf(59081, 59081),
        intArrayOf(59100, 59120),
        intArrayOf(59123, 59153),
        intArrayOf(59170, 59179),
        intArrayOf(59190, 59237),
        intArrayOf(59241, 59262),
        intArrayOf(59268, 59270),
        // Abrup Basin / MONAD: its NPCs stood only on maps v265 removed
        intArrayOf(64010, 64015),
        intArrayOf(64017, 64031),
        intArrayOf(64033, 64033),
        intArrayOf(64035, 64041),
        intArrayOf(64043, 64049),
        intArrayOf(64051, 64053),
        intArrayOf(64060, 64065),
        intArrayOf(64067, 64068),
        intArrayOf(64070, 64074),
        intArrayOf(64076, 64081),
        intArrayOf(64083, 64092),
        intArrayOf(64100, 64105),
        intArrayOf(64107, 64114),
        intArrayOf(64116, 64116),
        intArrayOf(64118, 64123),
        intArrayOf(64125, 64136),
        intArrayOf(64138, 64140),
        intArrayOf(64142, 64145),
        intArrayOf(64149, 64152),
        intArrayOf(64191, 64192),
        intArrayOf(64208, 64208),
        intArrayOf(64211, 64212),
        intArrayOf(64859, 64860),
        intArrayOf(500487, 500493),
        // NPCs or maps missing from the data (Star Planet, Blackgate, the Gray aliens, Epic Dungeon and a few
        // others)
        intArrayOf(8142, 8142),
        intArrayOf(27113, 27115),
        intArrayOf(28750, 28753),
        intArrayOf(28755, 28756),
        intArrayOf(28768, 28768),
        intArrayOf(28779, 28780),
        intArrayOf(43701, 43701),
        intArrayOf(43704, 43705),
        intArrayOf(43721, 43722),
        intArrayOf(43750, 43750),
        intArrayOf(43755, 43765),
        intArrayOf(43770, 43771),
        intArrayOf(43774, 43774),
        intArrayOf(43776, 43778),
        intArrayOf(48000, 48008),
        intArrayOf(48010, 48010),
        intArrayOf(59517, 59517),
        intArrayOf(61133, 61142),
        intArrayOf(62035, 62035),
        // Nautilus: Bartol and Serryl stood only on the hallways v265 removed
        intArrayOf(2207, 2207),
        intArrayOf(2900, 2934),
        intArrayOf(2936, 2938),
        intArrayOf(2946, 2947),
        // Princess No: her chamber 811000599 is gone, so she can't be fought
        intArrayOf(5869, 5869),
        intArrayOf(68094, 68094),
        // Alien Dimension: all its maps are gone; Dr. Bing stood only there
        intArrayOf(17206, 17206),
    )

    private val IDS: MutableSet<Int> = HashSet<Int>().apply {
        for (r in RANGES) {
            for (id in r[0]..r[1]) {
                add(id)
            }
        }
    }

    private val UNREACHABLE: MutableSet<Int> = HashSet<Int>().apply {
        for (r in UNREACHABLE_RANGES) {
            for (id in r[0]..r[1]) {
                add(id)
            }
        }
    }

    @JvmStatic
    fun contains(questId: Int): Boolean = IDS.contains(questId)

    /** @return whether the v265 data can no longer run this quest (blocked or not) */
    @JvmStatic
    fun isUnreachable(questId: Int): Boolean = UNREACHABLE.contains(questId)

    @JvmStatic
    fun size(): Int = IDS.size
}
