package net.swordie.ms.constants

import net.swordie.ms.ServerSettings
import net.swordie.ms.util.Position

/**
 * The constants of every boss fight: their maps, their monsters, their HP and the timers of their phases.
 *
 * The numbers are the v272 client's (Mob.wz, Map.wz and BossParty.img) unless a comment says otherwise; every cut of the
 * patch notes goes through [BossHpCuts], so resources/data/boss-hp-cuts.tsv still rules them.
 */
object BossConstants {

    //  Zakum --------------------------------------------------------------------------------------------------------------
    const val EASY_ZAKUM_FIELD: Int = 280030200
    const val NORMAL_ZAKUM_FIELD: Int = 280030100
    const val HARD_ZAKUM_FIELD: Int = 280030000

    const val EASY_ZAKUM_BODY: Int = 8800022
    const val NORMAL_ZAKUM_BODY: Int = 8800002
    const val HARD_ZAKUM_BODY: Int = 8800102
    //  Balrog -------------------------------------------------------------------------------------------------------------
    const val EASY_BALROG_FIELD: Int = 105100400
    const val NORMAL_BALROG_FIELD: Int = 105100300
    /** Body, left arm, right arm: their Mob.wz maxHP adds up to the HP-tag mob's, which takes their hits. */
    @JvmField
    val EASY_BALROG_PARTS: IntArray = intArrayOf(8830007, 8830008, 8830009)
    @JvmField
    val NORMAL_BALROG_PARTS: IntArray = intArrayOf(8830000, 8830001, 8830002)
    const val EASY_BALROG_HP_TAG: Int = 8830010
    const val NORMAL_BALROG_HP_TAG: Int = 8830003
    /** The sealed left arm (maxHP 1, Mob.wz revive = the left arm) that holds the fight's first minutes. */
    const val EASY_BALROG_SEAL: Int = 8830013
    const val NORMAL_BALROG_SEAL: Int = 8830006
    //  Lotus --------------------------------------------------------------------------------------------------------------
    //      General
    const val LOTUS_TIMER: Int = 30 * 60 // Minutes
    /** Minutes an unfinished entry locks the boss's group; GMS has none (a forfeit re-enters at once). */
    @JvmStatic
    fun entryCooldownMinutes(): Int = ServerSettings.getInt("boss.entryCooldownMinutes", 0)
    //      Normal Lotus
    const val LOTUS_P3: Int = 8950002
    @JvmField
    val LOTUS_NORMAL_HP_1: Long = BossHpCuts.cut("Lotus", "Normal", 472_500_000_000L) // maplestorywiki.net (GMS)
    @JvmField
    val LOTUS_NORMAL_HP_2: Long = BossHpCuts.cut("Lotus", "Normal", 472_500_000_000L) // maplestorywiki.net (GMS)
    @JvmField
    val LOTUS_NORMAL_HP_3: Long = BossHpCuts.cut("Lotus", "Normal", 630_000_000_000L) // wiki (GMS, 2022)
    const val LOTUS_NORMAL_DEATHCOUNT: Int = 5
    //      Hard Lotus
    @JvmField
    val LOTUS_HARD_HP_1: Long = BossHpCuts.cut("Lotus", "Hard", 9_985_500_000_000L) // maplestorywiki.net (GMS)
    @JvmField
    val LOTUS_HARD_HP_2: Long = BossHpCuts.cut("Lotus", "Hard", 9_985_500_000_000L) // maplestorywiki.net (GMS)
    @JvmField
    val LOTUS_HARD_HP_3: Long = BossHpCuts.cut("Lotus", "Hard", 13_314_000_000_000L) // maplestorywiki.net (GMS)
    const val LOTUS_HARD_P3: Int = 8950102
    const val LOTUS_HARD_DEATHCOUNT: Int = 5
    // The v265 Lotus (Mob.wz patternSys, maps fieldType 368/369/370). Index 0 Normal, 1 Hard, 2 Extreme.
    // Phase maps base + 100 / + 300 / + 500, treasure + 600; monsters base + 0 / + 1 / + 2, reward core + 3.
    @JvmField
    val LOTUS_V265_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard", "Extreme")
    @JvmField
    val LOTUS_V265_FIELD_BASE: IntArray = intArrayOf(350066000, 350067000, 350068000)
    @JvmField
    val LOTUS_V265_MOB_BASE: IntArray = intArrayOf(8881100, 8881150, 8881200)
    @JvmField
    val LOTUS_V265_HP: Array<LongArray> = BossHpCuts.cut("Lotus", LOTUS_V265_MODE_NAMES, arrayOf(
        longArrayOf(472_500_000_000L, 472_500_000_000L, 630_000_000_000L),
        longArrayOf(9_985_500_000_000L, 9_985_500_000_000L, 13_314_000_000_000L),
        longArrayOf(543_300_000_000_000L, 543_300_000_000_000L, 724_400_000_000_000L)))
    // phase 1's body and its pattern monsters (base + 0 / + 4 / + 10 / + 11), every mode
    @JvmField
    val LOTUS_V265_PHASE_ONE_OFFSETS: IntArray = intArrayOf(0, 4, 10, 11)
    /** @return whether the monster is phase 1 of a v265 Lotus mode (their init carries an extra block, as GMS sends) */
    @JvmStatic
    fun isLotusV265PhaseOneMob(templateId: Int): Boolean {
        for (base in LOTUS_V265_MOB_BASE) {
            for (off in LOTUS_V265_PHASE_ONE_OFFSETS) {
                if (templateId == base + off) {
                    return true
                }
            }
        }
        return false
    }
    /** @return the v265 Lotus mode whose maps hold this field, or -1 */
    @JvmStatic
    fun getLotusV265Mode(fieldId: Int): Int {
        for (m in LOTUS_V265_FIELD_BASE.indices) {
            if (fieldId >= LOTUS_V265_FIELD_BASE[m] && fieldId <= LOTUS_V265_FIELD_BASE[m] + 600) {
                return m
            }
        }
        return -1
    }
    // Black Mage (Limina, fieldType 208..211 for phases 1..4). Index 0 Hard, 1 Extreme.
    @JvmField
    val BLACK_MAGE_MODE_NAMES: Array<String> = arrayOf("Hard", "Extreme")
    @JvmField
    val BLACK_MAGE_FIELDS: Array<IntArray> = arrayOf(
        intArrayOf(450013100, 450013300, 450013500, 450013700, 450013750),
        intArrayOf(450013910, 450013930, 450013950, 450013970, 450013980))
    @JvmField
    val BLACK_MAGE_MODE_KEYS: Array<String> = arrayOf("hard", "extreme") // resources/data/blackmage-fight.tsv
    const val BLACK_MAGE_P4: Int = 8880504
    const val BLACK_MAGE_GENESIS_CRUX: Int = 8880518 // phase 4 body (pay table), reward box
    /** Mob skill 249 (the attacks' disease): level 1 is the Curse of Creation, the other the Curse of Destruction. */
    const val BLACK_MAGE_CURSE_SKILL: Int = 249
    const val BLACK_MAGE_CURSE_CREATION_LEVEL: Int = 1
    /** Both curses at once (GMS): the hit effect and the Seal the life loss brings, as mob skill {id, level}. */
    @JvmField
    val BLACK_MAGE_LIFE_LOSS_HIT: IntArray = intArrayOf(176, 45)
    @JvmField
    val BLACK_MAGE_LIFE_LOSS_SEAL: IntArray = intArrayOf(120, 39)
    /** GMS sends the curses for half their MobSkill.img time (3 s for time 6). */
    const val BLACK_MAGE_CURSE_TIME_PERCENT: Int = 50
    /** The Black Mage's death count window (OPEN_UI on every phase map, GMS) and how long a phase 4 mark stays. */
    const val BLACK_MAGE_DEATH_COUNT_UI: Int = 1204
    const val BLACK_MAGE_MARK_SECONDS: Int = 30
    @JvmField
    val BLACK_MAGE_HP: Array<LongArray> = BossHpCuts.cut("Black Mage", BLACK_MAGE_MODE_NAMES, arrayOf(
        longArrayOf(63_000_000_000_000L, 115_500_000_000_000L, 157_500_000_000_000L, 136_500_000_000_000L),
        longArrayOf(1_180_000_000_000_000L, 1_191_000_000_000_000L, 1_285_000_000_000_000L, 1_155_000_000_000_000L))) // Extreme (maplestorywiki estimates; Mob.wz hides maxHP)
    /** Extreme's Genesis Crux: the client's boss window record 35383, Artifact mission 149 and mileage quest 26632 name it. */
    const val BLACK_MAGE_GENESIS_CRUX_EXTREME: Int = 8880548
    /** The monster a kill counts as for clear records: the Hard crux both modes spawn counts as Extreme's in an Extreme map. */
    @JvmStatic
    fun clearCreditMob(templateId: Int, fieldId: Int): Int {
        if (templateId == BLACK_MAGE_GENESIS_CRUX && getBlackMageMode(fieldId) == 1) {
            return BLACK_MAGE_GENESIS_CRUX_EXTREME
        }
        return templateId
    }
    /** @return the Black Mage mode whose maps hold this field, or -1 */
    @JvmStatic
    fun getBlackMageMode(fieldId: Int): Int {
        for (m in BLACK_MAGE_FIELDS.indices) {
            for (f in BLACK_MAGE_FIELDS[m]) {
                if (f == fieldId) {
                    return m
                }
            }
        }
        return -1
    }

    @JvmStatic
    fun lotusV265Core(mode: Int): Int = LOTUS_V265_MOB_BASE[mode] + 3
    //      Falling Foothold
    const val LOTUS_FALLING_FOOTHOLD_CHANCE: Int = 60 // 60% chance of spawning when MobSkill Used
    const val LOTUS_FALLING_FOOTHOLD_WIDTH: Int = 90 // value used for both  left distance & right distance
    const val LOTUS_FALLING_FOOTHOLD_DURATION: Int = 10 // 10 seconds
    const val LOTUS_FALLING_FOOTHOLD_SHOCK_TERRAIN_DELAY: Int = 2500 // ms  after falling footholds land, will the shock terrain start
    //      Toss Skill
    const val LOTUS_AMOUNT_OF_BEAMS: Int = 3
    //      Obstacle Atoms
    const val LOTUS_OBSTACLE_ATOM_VELOCITY: Int = 9 // Velocity at which the Obstacle Atoms fall down.

    const val LOTUS_BLUE_ATOM_EXECUTION_DELAY: Int = 1500 // in ms. Delay between method executions
    const val LOTUS_BLUE_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val LOTUS_BLUE_ATOM_PROP: Int = 25 // % chance of actually spawning in
    const val LOTUS_BLUE_ATOM_DAMAGE: Int = 25 // % of Max HP

    const val LOTUS_YELLOW_ATOM_EXECUTION_DELAY: Int = 1750 // in ms. Delay between method executions
    const val LOTUS_YELLOW_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val LOTUS_YELLOW_ATOM_PROP: Int = 20 // % chance of actually spawning in
    const val LOTUS_YELLOW_ATOM_DAMAGE: Int = 45 // % of Max HP

    const val LOTUS_PURPLE_ATOM_EXECUTION_DELAY: Int = 2000 // in ms. Delay between method executions
    const val LOTUS_PURPLE_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val LOTUS_PURPLE_ATOM_PROP: Int = 15 // % chance of actually spawning in
    const val LOTUS_PURPLE_ATOM_DAMAGE: Int = 75 // % of Max HP
    //      Hard Lotus
    const val LOTUS_ROBOT_ATOM_EXECUTION_DELAY: Int = 3000 // in ms. Delay between method executions
    const val LOTUS_ROBOT_ATOM_AMOUNT: Int = 2 // max amount of Atoms spawning attempts in 1 call
    const val LOTUS_ROBOT_ATOM_PROP: Int = 10 // % chance of actually spawning in
    const val LOTUS_ROBOT_ATOM_DAMAGE: Int = 90 // % of Max HP
    //      Stage 3
    const val LOTUS_CRUSHER_ATOM_EXECUTION_DELAY: Int = 10000 // in ms. Delay between method executions
    const val LOTUS_CRUSHER_ATOM_AMOUNT: Int = 2 // max amount of Atoms spawning attempts in 1 call
    const val LOTUS_CRUSHER_ATOM_PROP: Int = 50 // % chance of actually spawning in
    const val LOTUS_CRUSHER_ATOM_DAMAGE: Int = 100 // % of Max HP

    //  Root Abyss ---------------------------------------------------------------------------------------------------------
    const val NORMAL_CRIMSON_QUEEN_SIMMERING: Int = 8920100
    const val NORMAL_CRIMSON_QUEEN_JOYOUS: Int = 8920101
    const val NORMAL_CRIMSON_QUEEN_WRATHFUL: Int = 8920102
    const val NORMAL_CRIMSON_QUEEN_SORROWFUL: Int = 8920103

    const val CHAOS_CRIMSON_QUEEN_SIMMERING: Int = 8920000
    const val CHAOS_CRIMSON_QUEEN_JOYOUS: Int = 8920001
    const val CHAOS_CRIMSON_QUEEN_WRATHFUL: Int = 8920002
    const val CHAOS_CRIMSON_QUEEN_SORROWFUL: Int = 8920003

    const val CRIMSON_QUEEN_NORMAL_BOX: Int = 8920106
    const val PIERRE_NORMAL_BOX: Int = 8900103
    const val BOSS_CLEARED_SECONDS: Int = 5 * 60
    const val VELLUM_NORMAL: Int = 8930100

    const val CRIMSON_QUEEN_CHAOS_BOX: Int = 8920006
    const val PIERRE_CHAOS_BOX: Int = 8900003
    const val QUEEN_CHAOS: Int = 8920002
    const val VELLUM_CHAOS: Int = 8930000
    //Pierre-----------------------------------------------------------------------------------------------------------
    const val PIERRE_CHAOS_FIELDID: Int = 105200610
    const val PIERRE_NORMAL_FIELDID: Int = 105200210

    const val PIERRE_CHAOS_PURPLE: Int = 8900000
    const val PIERRE_CHAOS_RED: Int = 8900001
    const val PIERRE_CHAOS_BLUE: Int = 8900002

    const val PIERRE_NORMAL_PURPLE: Int = 8900100
    const val PIERRE_NORMAL_RED: Int = 8900101
    const val PIERRE_NORMAL_BLUE: Int = 8900102
    //Von Bon ---------------------------------------------------------------------------------------------------------
    //      Obstacle Atoms
    const val VON_BON_ATOM_MIN_VELOCITY: Int = 3 // Min Velocity at which the Obstacle Atoms fall down.
    const val VON_BON_ATOM_MAX_VELOCITY: Int = 8 // Max Velocity at which the Obstacle Atoms fall down.

    const val VON_BON_GREEN_ATOM_EXECUTION_DELAY: Int = 750 // in ms. Delay between method executions
    const val VON_BON_GREEN_ATOM_AMOUNT: Int = 4 // max amount of Atoms spawning attempts in 1 call
    const val VON_BON_GREEN_ATOM_PROP: Int = 30 // % chance of actually spawning in
    const val VON_BON_GREEN_ATOM_DAMAGE: Int = 30 // % of Max HP

    const val VON_BON_BLUE_ATOM_EXECUTION_DELAY: Int = 1000 // in ms. Delay between method executions
    const val VON_BON_BLUE_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val VON_BON_BLUE_ATOM_PROP: Int = 20 // % chance of actually spawning in
    const val VON_BON_BLUE_ATOM_DAMAGE: Int = 50 // % of Max HP

    const val VON_BON_PURPLE_ATOM_EXECUTION_DELAY: Int = 2000 // in ms. Delay between method executions
    const val VON_BON_PURPLE_ATOM_AMOUNT: Int = 2 // max amount of Atoms spawning attempts in 1 call
    const val VON_BON_PURPLE_ATOM_PROP: Int = 10 // % chance of actually spawning in
    const val VON_BON_PURPLE_ATOM_DAMAGE: Int = 100 // % of Max HP

    const val VON_BON_TIME_SHIFT: Int = 7 //s
    const val VON_BON_TIME: Int = 600 //seconds

    const val VON_BON_NORMAL: Int = 8910100
    const val VON_BON_NORMAL_FIELDID: Int = 105200110
    const val VON_BON_NORMAL_REALM_FIELDID: Int = 105200520
    const val VON_BON_NORMAL_DISEMBODIED: Int = 8910101

    const val VON_BON_CHAOS: Int = 8910000
    const val VON_BON_CHAOS_FIELDID: Int = 105200510
    const val VON_BON_CHAOS_REALM_FIELDID: Int = 105200520
    const val VON_BON_CHAOS_DISEMBODIED: Int = 8910001
    //  Gollux -------------------------------------------------------------------------------------------------------------
    //      General
    const val GOLLUX_TIME: Int = 30 * 60 // 30 minutes
    const val GOLLUX_DEATH_COUNT: Int = 5 // starting amount of Death Count
    const val MAX_GOLLUX_STACKS: Int = 5
    const val GOLLUX_SPAWN_KEY: String = "Spawned"
    const val GOLLUX_FINISHED_KEY: String = "Killed"

    const val GOLLUX_ABDOMEN_HP: Long = 990000000 // 990mil HP
    const val GOLLUX_L_SHOULDER_HP: Long = 990000000 // 990mil HP
    const val GOLLUX_R_SHOULDER_HP: Long = 990000000 // 990mil HP
    // Gollux's head by phase (jaw, eyes, jewel): GMS values from maplestorywiki.net
    const val EASY_GOLLUX_HEAD_JAW: Long = 50_000_000L
    const val EASY_GOLLUX_HEAD_EYES: Long = 50_000_000L
    const val EASY_GOLLUX_HEAD_JEWEL: Long = 10_000_000L

    const val NORMAL_GOLLUX_HEAD_JAW: Long = 3_000_000_000L
    const val NORMAL_GOLLUX_HEAD_EYES: Long = 3_000_000_000L
    const val NORMAL_GOLLUX_HEAD_JEWEL: Long = 600_000_000L

    const val HARD_GOLLUX_HEAD_JAW: Long = 75_000_000_000L
    const val HARD_GOLLUX_HEAD_EYES: Long = 75_000_000_000L
    const val HARD_GOLLUX_HEAD_JEWEL: Long = 15_000_000_000L

    const val HELL_GOLLUX_HEAD_JAW: Long = 350_000_000_000L // maplestorywiki.net (GMS): head phase 1
    const val HELL_GOLLUX_HEAD_EYES: Long = 350_000_000_000L // head phase 2
    const val HELL_GOLLUX_HEAD_JEWEL: Long = 70_000_000_000L // head phase 3

    const val GOLLUX_REWARD_EASY: Int = 9601459
    const val GOLLUX_REWARD_NORMAL: Int = 9601460
    const val GOLLUX_REWARD_HARD: Int = 9601461
    const val GOLLUX_REWARD_HELL: Int = 9601462
    //  Magnus -------------------------------------------------------------------------------------------------------------
    //      General
    const val HARD_MAGNUS_TEMPLATE: Int = 8880000
    const val NORMAL_MAGNUS_TEMPLATE: Int = 8880002
    const val EASY_MAGNUS_TEMPLATE: Int = 8880010
    const val EASY_MAGNUS_MAPID: Int = 401060300
    const val NORMAL_MAGNUS_MAPID: Int = 401060200
    const val HARD_MAGNUS_MAPID: Int = 401060100

    const val MAGNUS_TIME: Int = 30 * 60
    const val MAGNUS_DEATHCOUNT: Int = 15 // 15 death count

    const val V_MAGNUS_TEMPLATE: Int = 9001059
    const val V_QUEST_MAGNUS_HP: Long = 25_000_000_000L
    //      Hekaton
    const val HEKATON_OBSTACLE_ATOM_VELOCITY: Int = 5 // Velocity at which the Obstacle Atoms fall down.
    const val HEKATON_RED_ATOM_EXECUTION_DELAY: Int = 1500 // in ms. Delay between method executions
    const val HEKATON_RED_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val HEKATON_RED_ATOM_PROP: Int = 30 // % chance of actually spawning in
    const val HEKATON_RED_ATOM_DAMAGE: Int = 10 // % of Max HP
    //      Obstacle Atoms
    const val MAGNUS_OBSTACLE_ATOM_VELOCITY: Int = 5 // Velocity at which the Obstacle Atoms fall down.

    const val MAGNUS_GREEN_ATOM_EXECUTION_DELAY: Int = 1000 // in ms. Delay between method executions
    const val MAGNUS_GREEN_ATOM_AMOUNT: Int = 4 // max amount of Atoms spawning attempts in 1 call
    const val MAGNUS_GREEN_ATOM_PROP: Int = 35 // % chance of actually spawning in
    const val MAGNUS_GREEN_ATOM_DAMAGE: Int = 25 // % of Max HP

    const val MAGNUS_BLUE_ATOM_EXECUTION_DELAY: Int = 750 // in ms. Delay between method executions
    const val MAGNUS_BLUE_ATOM_AMOUNT: Int = 4 // max amount of Atoms spawning attempts in 1 call
    const val MAGNUS_BLUE_ATOM_PROP: Int = 30 // % chance of actually spawning in
    const val MAGNUS_BLUE_ATOM_DAMAGE: Int = 50 // % of Max HP

    const val MAGNUS_PURPLE_ATOM_EXECUTION_DELAY: Int = 2000 // in ms. Delay between method executions
    const val MAGNUS_PURPLE_ATOM_AMOUNT: Int = 3 // max amount of Atoms spawning attempts in 1 call
    const val MAGNUS_PURPLE_ATOM_PROP: Int = 25 // % chance of actually spawning in
    const val MAGNUS_PURPLE_ATOM_DAMAGE: Int = 100 // % of Max HP
    // meteor damage (% max HP) by mode: green / blue / purple
    const val EASY_MAGNUS_GREEN_ATOM_DAMAGE: Int = 10
    const val EASY_MAGNUS_BLUE_ATOM_DAMAGE: Int = 30
    const val EASY_MAGNUS_PURPLE_ATOM_DAMAGE: Int = 50
    const val NORMAL_MAGNUS_GREEN_ATOM_DAMAGE: Int = 50
    const val NORMAL_MAGNUS_BLUE_ATOM_DAMAGE: Int = 60
    const val NORMAL_MAGNUS_PURPLE_ATOM_DAMAGE: Int = 80
    const val HARD_MAGNUS_GREEN_ATOM_DAMAGE: Int = 50
    const val HARD_MAGNUS_BLUE_ATOM_DAMAGE: Int = 80
    const val HARD_MAGNUS_PURPLE_ATOM_DAMAGE: Int = 100
    //  Horntail -------------------------------------------------------------------------------------------------------
    //      General
    const val HORNTAIL_DEATH_COUNT: Int = 5
    const val HORNTAIL_PROGRESS: String = "HorntailProgress"
    const val DEAD_HORNTAIL_HEAD_A: Int = 8810010
    const val DEAD_HORNTAIL_HEAD_B: Int = 8810011
    const val DEAD_HORNTAIL_HEAD_C: Int = 8810012
    const val DEAD_HORNTAIL_LEFT_HAND: Int = 8810013
    const val DEAD_HORNTAIL_RIGHT_HAND: Int = 8810014
    const val DEAD_HORNTAIL_WINGS: Int = 8810015
    const val DEAD_HORNTAIL_LEGS: Int = 8810016
    const val DEAD_HORNTAIL_TAILS: Int = 8810017
    // Easy
    const val HORNTAIL_EASY: Int = 8810214
    const val EASY_HORNTAIL_TIME: Int = 75 * 60 // 1 hr, 15 min timer

    const val EASY_HORNTAIL_HEAD_1: Int = 8810200
    const val EASY_HORNTAIL_HEAD_2: Int = 8810201

    const val EASY_HORNTAIL_HEAD_A: Int = 8810202
    const val EASY_HORNTAIL_HEAD_B: Int = 8810203
    const val EASY_HORNTAIL_HEAD_C: Int = 8810204
    const val EASY_HORNTAIL_LEFT_HAND: Int = 8810205
    const val EASY_HORNTAIL_RIGHT_HAND: Int = 8810206
    const val EASY_HORNTAIL_WINGS: Int = 8810207
    const val EASY_HORNTAIL_LEGS: Int = 8810208
    const val EASY_HORNTAIL_TAIL: Int = 8810209

    const val EASY_HORNTAIL_FIELDID_1: Int = 240_060_002
    const val EASY_HORNTAIL_FIELDID_2: Int = 240_060_102
    const val EASY_HORNTAIL_FIELDID_3: Int = 240_060_300
    // Normal
    const val HORNTAIL_NORMAL: Int = 8810018

    const val NORMAL_HORNTAIL_HEAD_1: Int = 8810000
    const val NORMAL_HORNTAIL_HEAD_2: Int = 8810001

    const val NORMAL_HORNTAIL_HEAD_A: Int = 8810002
    const val NORMAL_HORNTAIL_HEAD_B: Int = 8810003
    const val NORMAL_HORNTAIL_HEAD_C: Int = 8810004
    const val NORMAL_HORNTAIL_LEFT_HAND: Int = 8810005
    const val NORMAL_HORNTAIL_RIGHT_HAND: Int = 8810006
    const val NORMAL_HORNTAIL_WINGS: Int = 8810007
    const val NORMAL_HORNTAIL_LEGS: Int = 8810008
    const val NORMAL_HORNTAIL_TAIL: Int = 8810009

    const val NORMAL_HORNTAIL_FIELDID_1: Int = 240_060_000
    const val NORMAL_HORNTAIL_FIELDID_2: Int = 240_060_100
    const val NORMAL_HORNTAIL_FIELDID_3: Int = 240_060_200
    // Chaos
    const val HORNTAIL_HARD: Int = 8810122
    const val CHAOS_HORNTAIL_TIME: Int = 150 * 60 // 2 hrs, 30 min timer

    const val CHAOS_HORNTAIL_HEAD_1: Int = 8810100
    const val CHAOS_HORNTAIL_HEAD_2: Int = 8810101

    const val CHAOS_HORNTAIL_HEAD_A: Int = 8810102
    const val CHAOS_HORNTAIL_HEAD_B: Int = 8810103
    const val CHAOS_HORNTAIL_HEAD_C: Int = 8810104
    const val CHAOS_HORNTAIL_LEFT_HAND: Int = 8810105
    const val CHAOS_HORNTAIL_RIGHT_HAND: Int = 8810106
    const val CHAOS_HORNTAIL_WINGS: Int = 8810107
    const val CHAOS_HORNTAIL_LEGS: Int = 8810108
    const val CHAOS_HORNTAIL_TAIL: Int = 8810109
    const val CHAOS_HORNTAIL: Int = 8810118
    /** Summoned by the gem; at its Mob.wz removeAfter it revives into the parts and Horntail itself. */
    const val CHAOS_HORNTAIL_SUMMON: Int = 8810130

    const val CHAOS_HORNTAIL_FIELDID_1: Int = 240_060_001
    const val CHAOS_HORNTAIL_FIELDID_2: Int = 240_060_101
    const val CHAOS_HORNTAIL_FIELDID_3: Int = 240_060_201
    //  Hilla --------------------------------------------------------------------------------------------------------------
    //      General
    const val HILLA_NORMAL: Int = 8870000
    const val HILLA_HARD: Int = 8870100
    const val HILLA_HARD_HP: Long = 16_800_000_000L // wiki (GMS, 2022)
    const val EASY_HILLA_TIME: Int = 30 * 60 // 1 hr, 15 min timer
    const val NORMAL_HILLA_TIME: Int = 150 * 60 // 2 hrs, 30 min timer
    //  Von Leon -----------------------------------------------------------------------------------------------------------
    const val VON_LEON_SUMMON_NPC: Int = 2161000

    const val VON_LEON_TIME: Int = 30 * 60 // 30 min timer

    const val VON_LEON_DEATHCOUNT: Int = 5
    const val VON_LEON_EASY_FIELDID: Int = 211070300
    const val VON_LEON_NORMAL_FIELDID: Int = 211070500
    const val VON_LEON_HARD_FIELDID: Int = 211070400
    const val VON_LEON_PRISON_EASY_FIELDID: Int = 211070101
    const val VON_LEON_PRISON_NORMAL_FIELDID: Int = 211070103
    const val VON_LEON_PRISON_HARD_FIELDID: Int = 211070105
    const val VON_LEON_EASY: Int = 8840007 // old 8840007
    const val VON_LEON_NORMAL: Int = 8840000 // old 8840000
    const val VON_LEON_HARD: Int = 8840014
    const val VON_LEON_HARD_HP: Long = 10_500_000_000L // wiki (GMS, 2022)
    //  Cygnus -------------------------------------------------------------------------------------------------------------
    const val CYGNUS_TIME: Int = 30 * 60 // 30 min timer
    const val CYGNUS_NORMAL: Int = 8850011
    const val CYGNUS_FLAMES_DELAY: Int = 2500 //ms
    const val CYGNUS_NORMAL_MAP: Int = 271040100
    //  Arkarium -----------------------------------------------------------------------------------------------------------
    const val ARKARIUM_TIME: Int = 30 * 60 // 30 min timer
    const val ARKARIUM_EASY: Int = 8860005
    const val ARKARIUM_EASY_HP: Long = 2_100_000_000L // wiki (GMS, 2022)
    const val ARKARIUM_EASY_FIELD: Long = 272_020_210
    const val ARKARIUM_EASY_BANMAP_FIELDID: Int = 272020300
    const val ARKARIUM_NORMAL: Int = 8860000
    const val ARKARIUM_NORMAL_HP: Long = 12_600_000_000L // wiki (GMS, 2022)
    const val ARKARIUM_NORMAL_FIELD: Long = 272_020_200
    const val ARKARIUM_NORMAL_BANMAP_FIELDID: Int = 272020500 // GMS v271
    const val ARKARIUM_NORMAL_NPC: Int = 2144010
    const val ARKARIUM_EASY_NPC: Int = 2144021
    const val ARKARIUM_NPC_X: Int = 320
    const val ARKARIUM_NPC_Y: Int = -190
    const val ARKARIUM_BOSS_X: Int = 346
    const val ARKARIUM_BOSS_Y: Int = -181
    const val ARKARIUM_NORMAL_ENTRANCE_FORM: Int = 8860010
    const val ARKARIUM_EASY_ENTRANCE_FORM: Int = 8860007
    const val ARKARIUM_WEATHER_ITEM: Int = 5120056
    const val ARKARIUM_WEATHER_SECONDS: Int = 10
    const val ARKARIUM_VOICE_VOLUME: Int = 100
    const val ARKARIUM_ENTRANCE_VOICE: String = "Voice.img/akayrum/2"
    const val ARKARIUM_QUESTION_VOICE: String = "Voice.img/akayrum/3"
    const val TWISTED_DARKNESS_DUPLICATE: Int = 8860003
    //  Pink Bean ----------------------------------------------------------------------------------------------------------
    const val ARIEL: Int = 8820002
    const val ARIEL_HP: Long = 1_580_000_000L // wiki (GMS, 2022)
    const val ARIEL_STATUE: Int = 8820019
    const val SOLOMON: Int = 8820003
    const val SOLOMON_HP: Long = 800_000_000L // wiki (GMS, 2022)
    const val SOLOMON_STATUE: Int = 8820020
    const val REX: Int = 8820004
    const val REX_HP: Long = 800_000_000L // wiki (GMS, 2022)
    const val REX_STATUE: Int = 8820021
    const val HUGIN: Int = 8820005
    const val HUGIN_HP: Long = 1_185_000_000L // wiki (GMS, 2022)
    const val HUGIN_STATUE: Int = 8820022
    const val MUNIN: Int = 8820006
    const val MUNIN_HP: Long = 1_185_000_000L // wiki (GMS, 2022)
    const val MUNIN_STATUE: Int = 8820023
    const val MUNIN_BANMAP_FIELDID: Int = 270050200

    const val CHAOS_ARIEL: Int = 8820102
    const val CHAOS_ARIEL_HP: Long = 37_800_000_000L
    const val CHAOS_SOLOMON: Int = 8820103
    const val CHAOS_SOLOMON_HP: Long = 21_000_000_000L
    const val CHAOS_REX: Int = 8820104
    const val CHAOS_REX_HP: Long = 21_000_000_000L
    const val CHAOS_HUGIN: Int = 8820105
    const val CHAOS_HUGIN_HP: Long = 25_200_000_000L
    const val CHAOS_MUNIN: Int = 8820106
    const val CHAOS_MUNIN_HP: Long = 25_200_000_000L
    const val CHAOS_MUNIN_BANMAP_FIELDID: Int = 270051200

    const val PINK_BEAN_TIME: Int = 30 * 60 // 30 min
    const val KIRSTON: Int = 2141000
    const val KIRSTON_X: Int = -171
    const val KIRSTON_Y: Int = -48
    const val PINK_BEAN: Int = 8820000
    const val PINK_BEAN_P2: Int = 8820001
    const val PINK_BEAN_HP_P1: Long = ARIEL_HP + SOLOMON_HP + REX_HP + HUGIN_HP + MUNIN_HP
    const val PINK_BEAN_HP_P2: Long = 2_100_000_000L // wiki (GMS, 2022)
    const val PINK_BEAN_FIELD: Int = 270050100
    const val CHAOS_PINK_BEAN_P1: Int = 8820100
    const val CHAOS_PINK_BEAN_P2: Int = 8820212
    const val CHAOS_PINK_BEAN_HP_P1: Long = CHAOS_ARIEL_HP + CHAOS_SOLOMON_HP + CHAOS_REX_HP + CHAOS_HUGIN_HP + CHAOS_MUNIN_HP
    const val CHAOS_PINK_BEAN_HP_P2: Long = 69_300_000_000L // current GMS total for its three bodies
    const val CHAOS_PINK_BEAN_FIELD: Int = 270051100
    const val PINK_BEAN_CTR: String = "bossesKilled"
    //  Papulatus ----------------------------------------------------------------------------------------------------------
    // Normal Papulatus: 16.6b total from the data's finalmaxHP, split 75/25 as Chaos (378b/126b of 504b)
    const val PAPULATUS_NORMAL_CLOCK_HP: Long = 12_450_000_000L
    const val PAPULATUS_NORMAL_HP: Long = 4_150_000_000L
    const val PAPULATUS_ALARM_CLOCK_COOLTIME_MILLIS: Int = 1000 * 60 * 2 // 2 minutes
    const val PAPULATUS_ALARM_CLOCK_MILLIS: Int = 1000 * 30 // 30 seconds
    // lasers (GMS Chaos): the first pair ~10 s in, on 10-25 s, then a 2 s fade and 8-12 s off
    const val PAPULATUS_LASER_INIT_COOLTIME_MILLIS: Int = 1000 * 10
    const val PAPULATUS_LASER_ON_MIN_MILLIS: Int = 1000 * 10
    const val PAPULATUS_LASER_ON_MAX_MILLIS: Int = 1000 * 25
    const val PAPULATUS_LASER_OFF_MIN_MILLIS: Int = 1000 * 8
    const val PAPULATUS_LASER_OFF_MAX_MILLIS: Int = 1000 * 12
    const val PAPULATUS_TWEEZERS: Int = 6
    const val PAPULATUS_TIME: Int = 30 * 60 // 30 minutes
    const val PAPULATUS_OTHERWORLD: Int = 8500015
    /** Where the clocktower maps place the Otherworld Papulatus (Map.wz life, x 445 on foothold 51). */
    const val PAPULATUS_OTHERWORLD_X: Int = 445
    const val PAPULATUS_OTHERWORLD_Y: Int = 26
    /** The portal's hit animation (Reactor.wz 2201004, 8 frames); GMS v272 brings the Time Sphere 1.7-2.2 s after it. */
    const val PAPULATUS_TIME_SPHERE_DELAY_MILLIS: Int = 1700
    /** GMS v272 brings a new Otherworld Papulatus 0.7-0.9 s after Papulatus falls. */
    const val PAPULATUS_OTHERWORLD_RETURN_MILLIS: Int = 800
    const val PAPULATUS_SOLO_TIMER_MOB_COUNT: Int = 3 // 30 minutes

    const val PAPULATUS_EASY_P0: Int = 8500000
    const val PAPULATUS_EASY_P1: Int = 8500001
    const val PAPULATUS_EASY_P2: Int = 8500002
    const val PAPULATUS_EASY_DC: Int = 50
    const val PAPULATUS_NORMAL_P0: Int = 8500010
    const val PAPULATUS_NORMAL_P1: Int = 8500011
    const val PAPULATUS_NORMAL_P2: Int = 8500012
    const val PAPULATUS_NORMAL_DC: Int = 10
    const val PAPULATUS_CHAOS_P0: Int = 8500020
    const val PAPULATUS_CHAOS_P1: Int = 8500021
    const val PAPULATUS_CHAOS_P2: Int = 8500022
    const val PAPULATUS_CHAOS_DC: Int = 5
    //  Demian -------------------------------------------------------------------------------------------------------------
    const val DEMIAN_TIME: Int = 30 * 60 // 30 min
    const val BRAND_OF_SACRIFICE: Int = 80001974 // Skill ID
    // Hard 8880100/8880101, Normal 8880110/8880111 (map boss tags of 350160100/350160200, Hard Damien quests 16993/36116)
    const val DEMIAN_NORMAL_TEMPLATE_ID_1: Int = 8880110
    const val DEMIAN_NORMAL_TEMPLATE_ID_2: Int = 8880111
    const val DEMIAN_HARD_TEMPLATE_ID_1: Int = 8880100
    const val DEMIAN_HARD_TEMPLATE_ID_2: Int = 8880101
    const val DEMIAN_SHADOW_ZONE: Int = 8880102 // phase 2 add
    const val DEMIAN_FALLEN: Int = 8880103 // what phase 2 revives into; invincible

    @JvmField
    val DEMIAN_HP_NORMAL_1: Long = BossHpCuts.cut("Damien", "Normal", 840_000_000_000L) // wiki (GMS, 2022)
    @JvmField
    val DEMIAN_HP_NORMAL_2: Long = BossHpCuts.cut("Damien", "Normal", 360_000_000_000L) // wiki (GMS, 2022)
    @JvmField
    val DEMIAN_HP_HARD_1: Long = BossHpCuts.cut("Damien", "Hard", 25_200_000_000_000L) // wiki (GMS, 2022)
    @JvmField
    val DEMIAN_HP_HARD_2: Long = BossHpCuts.cut("Damien", "Hard", 10_800_000_000_000L) // wiki (GMS, 2022)
    // Sword
    const val DEMIAN_SWORD_VELOCITY: Int = 30 // default velocity
    const val DEMIAN_SWORD_TARGETING_VELOCITY: Int = 60 // default velocity when targeting
    // Stigma
    const val DEMIAN_MAX_STIGMA: Int = 7 // max stigma
    /** Phase 1 Damien (the whole fight's HP) ends at this HP % and the party moves on to phase 2. */
    const val DEMIAN_PHASE1_END_PERC: Int = 30
    /** The action phase 1 Damien plays as he leaves. */
    const val DEMIAN_PHASE1_END_ACTION: Int = 79
    /** From that action to his leaving and the move to the scene before phase 2 (GMS 6.5-6.9 s). */
    const val DEMIAN_PHASE1_END_DELAY: Int = 6500
    const val DEMIAN_PHASE1_END_NOTICE_TIME: Int = 8_000_000
    const val DEMIAN_PASSIVE_STIGMA_TIME: Int = 30 * 1000 // Every 30 seconds, users are hit with +1 stigma
    const val DEMIAN_STIGMA_INCINERATE_OBJECT_RESPAWN_TIME: Int = 20 * 1000 // Stigma Pillar spawns every 20seconds
    const val DEMIAN_STIGMA_INCINERATE_OBJECT_DURATION_TIME: Int = 10 * 1000 // Stigma Pillar lasts 10 seconds
    //  Ursus --------------------------------------------------------------------------------------------------------------
    const val URSUS_TEMPLATE_ID: Int = 8881000
    //  Gollux -------------------------------------------------------------------------------------------------------------
    @JvmField
    val GOLLUX_HP_MULTIPLIERS: Array<IntArray> = arrayOf(intArrayOf(1, 60, 300, 500), intArrayOf(1, 10, 150, 3000), intArrayOf(1, 10, 300, 30000))
    const val GOLLUX_FIRST_MAP: Int = 863010100
    const val GOLLUX_RIGHT_SHOULDER: Int = 863010330
    const val GOLLUX_LEFT_SHOULDER: Int = 863010430
    const val GOLLUX_HEAD_MAP: Int = 863010600
    /** @return whether this is one of the maps of the Gollux fight (Road to Gollux up to the Head) */
    /**
     * Gollux himself: the head's three phases (9390600-9390602), the shoulders and the abdomen (9390610-9390612)
     * and the reward monsters. Everything else in his maps is trash, even the monsters Mob.wz flags as bosses (the
     * cores and guards of the leg, torso and arm maps, 9390630-9390640).
     */
    @JvmStatic
    fun isGolluxPart(templateId: Int): Boolean =
        (templateId >= 9390600 && templateId <= 9390602) || (templateId >= 9390610 && templateId <= 9390612) ||
                (templateId >= GOLLUX_REWARD_EASY && templateId <= GOLLUX_REWARD_HELL)

    @JvmStatic
    fun isGolluxFightField(fieldId: Int): Boolean = fieldId >= 863010100 && fieldId <= GOLLUX_HEAD_MAP
    /**
     * @return whether this is one of Gollux's leg, torso and arm maps: their monsters spawn once and don't come back, so
     * the map can be cleared (its portals open when its core monsters are gone)
     */
    @JvmStatic
    fun isGolluxNoRespawnField(fieldId: Int): Boolean = fieldId >= 863010200 && fieldId <= GOLLUX_LEFT_SHOULDER
    const val GOLLUX_ABDOMEN: Int = 863010240
    @JvmField
    val GOLLUX_RIGHT_HAND_SKILLS: IntArray = intArrayOf(3, 5, 6, 8, 10)
    @JvmField
    val GOLLUX_LEFT_HAND_SKILLS: IntArray = intArrayOf(2, 4, 7, 9, 11)
    const val GOLLUX_BREATH_ATTACK: Int = 1
    //  Princess No --------------------------------------------------------------------------------------------------------
    const val PRINCESS_NO: Int = 9450022
    //  Akechi  ------------------------------------------------------------------------------------------------------------
    // 9601623 is the boss version in the v232 data (boss reward explosion, final max HP 120b); 9601622 is the story one.
    // [Maple Rewards] Defeat Normal Akechi Mitsuhide (66446) counts 9601623.
    const val AKECHI: Int = 9601623
    // GMS v264 notes (plans/class-history/sources/32522.txt:2610): "HP has been increased to 700,000,000,000 (Total HP of Phase 1 + Phase 2)".
    // Beats Mob.wz (9601622 at the 2.1b cap, 9601623 finalmaxHP 120b). No source gives the split: INFERRED 350b + 350b,
    // the wiki's "Estimated" 350b per phase (maplestorywiki.net) and the v264 notes' total.
    const val AKECHI_P1_HP: Long = 350_000_000_000L
    const val AKECHI_P2_HP: Long = 350_000_000_000L
    const val AKECHI_ENTRANCE: Int = 874000005 // Fort Asura Entrance
    // GMS v271 flow: cut 874004500 -> phase 1 874004550 (9601622) -> cut 874004600 -> phase 2 874004650 (9601623)
    const val AKECHI_FIELD: Int = 874004500
    const val AKECHI_P1_FIELD: Int = 874004550
    const val AKECHI_CUT_2: Int = 874004600
    const val AKECHI_FIELD_2: Int = 874004650
    const val AKECHI_P1: Int = 9601622
    const val AKECHI_REWARD_ALTAR: Int = 876005000
    const val AKECHI_SWORD: Int = 9601938
    const val AKECHI_REWARD_SECONDS: Int = 3
    //  Chosen Seren ------------------------------------------------------------------------------------------------------
    const val SEREN_ENTRANCE: Int = 410000670 // Cernium: Palace Main Hall
    // Index 0 Normal, 1 Hard, 2 Extreme. Each mode has its own maps (base + 20 phase 1, + 60 phase 2, + 80 treasure
    // room) and its own monsters (base + offset below), as in the v265 data.
    @JvmField
    val SEREN_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard", "Extreme")
    @JvmField
    val SEREN_FIELD_BASE: IntArray = intArrayOf(410002100, 410002000, 410002200)
    @JvmField
    val SEREN_MOB_BASE: IntArray = intArrayOf(8880630, 8880600, 8880650)
    const val SEREN_P1: Int = 0
    const val SEREN_DAWN: Int = 3
    const val SEREN_AVATAR_OF_NEROTA: Int = 5
    const val SEREN_NEROTAS_POWER: Int = 6
    const val SEREN_MIDDAY: Int = 7
    const val SEREN_DUSK: Int = 9
    const val SEREN_TWILIGHT: Int = 12
    const val SEREN_TREASURE_CHEST: Int = 14
    // maplestorywiki.net (GMS): phase 1, phase 2 (one bar over the four suns)
    @JvmField
    val SEREN_HP: Array<LongArray> = BossHpCuts.cut("Seren", SEREN_MODE_NAMES, arrayOf(
        longArrayOf(52_500_000_000_000L, 155_400_000_000_000L),
        longArrayOf(126_000_000_000_000L, 357_000_000_000_000L),
        longArrayOf(1_320_000_000_000_000L, 5_160_000_000_000_000L)))
    @JvmField
    val SEREN_AVATAR_HP: LongArray = BossHpCuts.cut("Seren", SEREN_MODE_NAMES, longArrayOf(800_000_000_000L, 2_000_000_000_000L, 20_000_000_000_000L))
    /** @return the Seren mode (0 Normal, 1 Hard, 2 Extreme) whose maps hold this field, or -1 */
    @JvmStatic
    fun getSerenMode(fieldId: Int): Int {
        for (m in SEREN_FIELD_BASE.indices) {
            if (fieldId >= SEREN_FIELD_BASE[m] && fieldId <= SEREN_FIELD_BASE[m] + 80) {
                return m
            }
        }
        return -1
    }

    @JvmStatic
    fun serenMob(mode: Int, offset: Int): Int = SEREN_MOB_BASE[mode] + offset

    @JvmStatic
    fun serenP1Field(mode: Int): Int = SEREN_FIELD_BASE[mode] + 20

    @JvmStatic
    fun serenP2Field(mode: Int): Int = SEREN_FIELD_BASE[mode] + 60

    @JvmStatic
    fun serenRewardField(mode: Int): Int = SEREN_FIELD_BASE[mode] + 80
    //  RanMaru ------------------------------------------------------------------------------------------------------------
    // General
    const val RANMARU_TIMER: Int = 60 * 60 // 60 min (GMS)
    const val RANMARU_DEATHCOUNT: Int = 10
    const val RANMARU_HARD_RECORD: Int = 501940
    const val RANMARU_HARD_RECORD_VALUE: String = "RANMARU_check=clear"
    const val RANMARU_SPAWN_KEY: String = "Spawned"
    @JvmField
    val RANMARU_LEFT_WALKER_NORMAL_POSITION: Position = Position(-781, -169)
    @JvmField
    val RANMARU_RIGHT_WALKER_NORMAL_POSITION: Position = Position(-69, -135)
    @JvmField
    val RANMARU_TOP_WALKER_NORMAL_POSITION: Position = Position(-329, -298)
    // Normal
    const val RANMARU_NORMAL_HP: Long = 1_000_000_000L // 1 bil HP
    const val RANMARU_NORMAL_BODY: Int = 9421581
    const val RANMARU_NORMAL_DEAD_BODY: Int = 9421582
    const val RANMARU_NORMAL_MAP: Int = 807300110
    const val RANMARU_RESTRAINED_SPIRIT_WALKER_NORMAL: Int = 9421575
    const val RANMARU_HEALING_SPIRIT_WALKER_NORMAL: Int = 9421576
    // Hard
    const val RANMARU_HARD_HP: Long = 10_500_000_000L // first body 9421583: no number in the data (2.1b cap), our own
    // 9421583 revives into 9421589 only (the other bodies are not in the chain); 9421589 finalmaxHP in the data
    const val RANMARU_HARD_FINAL_HP: Long = 84_000_000_000L
    const val RANMARU_HARD_BODY_1: Int = 9421583
    const val RANMARU_HARD_BODY_2: Int = 9421586
    const val RANMARU_HARD_BODY_3: Int = 9421587
    const val RANMARU_HARD_BODY_4: Int = 9421588
    const val RANMARU_HARD_BODY_5: Int = 9421589
    const val RANMARU_HARD_DEAD_BODY: Int = 9421584
    const val RANMARU_HARD_MAP: Int = 807300210
    const val RANMARU_RESTRAINED_SPIRIT_WALKER_HARD: Int = 9421577
    const val RANMARU_INFERNO_SPIRIT_WALKER_HARD: Int = 9421579
    const val RANMARU_HEALING_SPIRIT_WALKER_HARD: Int = 9421578
    const val RANMARU_WALL: Int = 9421585
    @JvmField
    val RANMARU_LEFT_WALL_START_POSITION: Position = Position(-1500, 123)
    @JvmField
    val RANMARU_RIGHT_WALL_START_POSITION: Position = Position(550, 123)
    const val RANMARU_DISTANCE_BETWEEN_WALLS: Int = 100
    const val RANMARU_WALL_MAX_COUNT: Int = 10

    //  Dorothy ------------------------------------------------------------------------------------------------------------
    const val DOROTHY_HP: Long = 85_500_000_000_000L // 85t

    //  Dorothy ------------------------------------------------------------------------------------------------------------
    const val GUARDIAN_ANGEL_SLIME_NORMAL: Int = 9210052
    const val GUARDIAN_ANGEL_SLIME_CHAOS: Int = 9210051
    // the fight itself (Ramuramu Valley): Normal level 220, Chaos level 250 (maplestorywiki.net, GMS)
    const val GUARDIAN_ANGEL_SLIME_ALTAR: Int = 160000000
    const val GUARDIAN_ANGEL_SLIME_NORMAL_FIELD: Int = 160060000
    const val GUARDIAN_ANGEL_SLIME_CHAOS_FIELD: Int = 160050000
    const val GUARDIAN_ANGEL_SLIME_NORMAL_MOB: Int = 8880711
    const val GUARDIAN_ANGEL_SLIME_CHAOS_MOB: Int = 8880700
    // Slime Treasure Chests: they appear where Guardian Angel Slime falls and hold the rewards; the Maple Rewards
    // quests (26613 Normal, 26622 Chaos) and Ramuramu's Crown for the Cutest (36016) count these.
    const val GUARDIAN_ANGEL_SLIME_NORMAL_CHEST: Int = 8880726
    const val GUARDIAN_ANGEL_SLIME_CHAOS_CHEST: Int = 8880725
    const val GUARDIAN_ANGEL_SLIME_CHEST_HP: Long = 100_000L // v271 game data: 100,000 HP, 1,000 fixed damage per hit
    @JvmField
    val GUARDIAN_ANGEL_SLIME_NORMAL_HP: Long = BossHpCuts.cut("Guardian Angel Slime", "Normal", 5_000_000_000_000L)
    @JvmField
    val GUARDIAN_ANGEL_SLIME_CHAOS_HP: Long = BossHpCuts.cut("Guardian Angel Slime", "Chaos", 90_000_000_000_000L)

    //  Lucid --------------------------------------------------------------------------------------------------------------
    const val LUCID_TIMER: Int = 30 * 60 // 30 min timer
    const val LUCID_DEATHCOUNT: Int = 10
    const val LUCID_WELCOME_BARRAGE_COOLTIME: Int = 120 * 1000 // 120 seconds

    const val LUCID_TEMPLATE_ID_1: Int = 8880140
    const val LUCID_TEMPLATE_ID_2: Int = 8880150

    const val LUCID_REWARD_BOX_EASY: Int = 8880156
    const val LUCID_REWARD_BOX_NORMAL: Int = 8880167
    const val LUCID_REWARD_BOX_HARD: Int = 8880177

    @JvmField
    val LUCID_HP_1: Long = BossHpCuts.cut("Lucid", "Normal", 12_000_000_000_000L) // wiki (GMS, 2022)
    @JvmField
    val LUCID_HP_2: Long = BossHpCuts.cut("Lucid", "Normal", 12_000_000_000_000L) // wiki (GMS, 2022)
    // Hard Lucid (Swordie Plus): its own templates, three phases (wiki, GMS 2022: 50.8t / 50.8t / 12t, 45 s phase 3)
    const val LUCID_HARD_TEMPLATE_ID_1: Int = 8880141
    const val LUCID_HARD_TEMPLATE_ID_2: Int = 8880151
    const val LUCID_HARD_TEMPLATE_ID_3: Int = 8880153
    @JvmField
    val LUCID_HARD_HP_1: Long = BossHpCuts.cut("Lucid", "Hard", 50_800_000_000_000L)
    @JvmField
    val LUCID_HARD_HP_2: Long = BossHpCuts.cut("Lucid", "Hard", 54_000_000_000_000L) // wiki: 54t
    @JvmField
    val LUCID_HARD_HP_3: Long = BossHpCuts.cut("Lucid", "Hard", 12_800_000_000_000L) // wiki: 10 lives of 1.28t, as one bar here
    const val LUCID_HARD_PHASE_3_TIME: Int = 45 // seconds
    const val LUCID_FIELD: Int = 450004100 // Normal: 450004100-450004300
    const val LUCID_HARD_FIELD: Int = 450004400 // Hard: 450004400-450004600
    // Easy Lucid: two phases at half of Normal's health (maplestorywiki.net, GMS: 6t / 6t, Lv. 220+, 30 min,
    // 10 deaths), in GMS v271's map set 450003800-450003960 (entry, P1 +40, collapse +80, P2 +120, reward +160; the
    // other sets step by 50), with its own Final Music Box (8880156).
    const val LUCID_EASY_TEMPLATE_ID_1: Int = 8880142
    const val LUCID_EASY_TEMPLATE_ID_2: Int = 8880155
    @JvmField
    val LUCID_EASY_HP_1: Long = BossHpCuts.cut("Lucid", "Easy", 6_000_000_000_000L)
    @JvmField
    val LUCID_EASY_HP_2: Long = BossHpCuts.cut("Lucid", "Easy", 6_000_000_000_000L)
    const val LUCID_EASY_FIELD: Int = 450003800 // Easy: 450003800-450003960

    @JvmStatic
    fun isLucidEasyField(fieldId: Int): Boolean = fieldId in 450003800..450003999
    /** From one Lucid map to the next in its difficulty's set (entry, phase 1, collapse, phase 2, reward). */
    @JvmStatic
    fun lucidStep(fieldId: Int): Int = if (isLucidEasyField(fieldId)) 40 else 50
    /** Lucid's first phase (the Dreaming Forest), in every difficulty's map set. */
    @JvmStatic
    fun isLucidPhase1Field(fieldId: Int): Boolean =
        fieldId == 450004150 || fieldId == 450004450 || fieldId == 450003840
    /** Lucid's second phase (Easy, Normal, Hard), the maps whose next map is the Final Music Box. */
    @JvmStatic
    fun isLucidPhase2Field(fieldId: Int): Boolean =
        fieldId == LUCID_EASY_FIELD + 3 * 40 || fieldId == LUCID_FIELD + 3 * 50 || fieldId == LUCID_HARD_FIELD + 3 * 50

    @JvmStatic
    fun isLucidHardField(fieldId: Int): Boolean = fieldId in 450004400..450004699

    //  Will -----------------------------------------------------------------------------------------------------------
    @JvmField
    val WILL_P1_HP: Long = BossHpCuts.cut("Will", "Normal", 4_200_000_000_000L)
    @JvmField
    val WILL_P2_HP: Long = BossHpCuts.cut("Will", "Normal", 6_300_000_000_000L)
    @JvmField
    val WILL_P3_HP: Long = BossHpCuts.cut("Will", "Normal", 10_500_000_000_000L)

    @JvmField
    val HARD_WILL_P1_HP: Long = BossHpCuts.cut("Will", "Hard", 21_000_000_000_000L)
    @JvmField
    val HARD_WILL_P2_HP: Long = BossHpCuts.cut("Will", "Hard", 31_500_000_000_000L)
    @JvmField
    val HARD_WILL_P3_HP: Long = BossHpCuts.cut("Will", "Hard", 52_500_000_000_000L)

    const val REAL_WILL_P1: Int = 8880340
    const val BLUE_WILL_P1: Int = 8880343
    const val PURPLE_WILL_P1: Int = 8880344
    const val WILL_P1_DUMMY_1: Int = 8880351
    const val WILL_P1_DUMMY_2: Int = 8880355

    const val WILL_P2: Int = 8880341
    const val WILL_P2_DUMMY_1: Int = 8880353
    const val WILL_P2_DUMMY_2: Int = 8880357

    const val WILL_P3: Int = 8880342
    const val WILL_P3_DUMMY_1: Int = 8880354
    const val WILL_P3_DUMMY_2: Int = 8880358

    const val HARD_REAL_WILL_P1: Int = 8880300
    const val HARD_BLUE_WILL_P1: Int = 8880303
    const val HARD_PURPLE_WILL_P1: Int = 8880304
    const val HARD_WILL_P1_DUMMY_1: Int = 8880321
    const val HARD_WILL_P1_DUMMY_2: Int = 8880325

    const val HARD_WILL_P2: Int = 8880301
    const val HARD_WILL_P2_DUMMY_1: Int = 8880323
    const val HARD_WILL_P2_DUMMY_2: Int = 8880327

    const val HARD_WILL_P3: Int = 8880302
    const val HARD_WILL_P3_DUMMY_1: Int = 8880324
    const val HARD_WILL_P3_DUMMY_2: Int = 8880328
    // Easy Will (v265 data: maps with mode 3, monsters 8880360+). maplestorywiki.net HP: 5.6t over phase 1's two
    // bars, 4.2t, 7t.
    /** Will's reward: the Lost Light Mirror in Fading Light (P3 map + 30), Easy / Normal / Hard; it drops the loot. */
    @JvmField
    val WILL_MIRROR: IntArray = intArrayOf(8950113, 8950114, 8950115)
    const val EASY_REAL_WILL_P1: Int = 8880360
    const val EASY_WILL_P2: Int = 8880361
    const val EASY_WILL_P3: Int = 8880362
    const val EASY_BLUE_WILL_P1: Int = 8880363
    const val EASY_PURPLE_WILL_P1: Int = 8880364
    const val EASY_WILL_P1_DUMMY_1: Int = 8880372
    const val EASY_WILL_P1_DUMMY_2: Int = 8880376
    const val EASY_WILL_P2_DUMMY_1: Int = 8880374
    const val EASY_WILL_P2_DUMMY_2: Int = 8880378
    const val EASY_WILL_P3_DUMMY_1: Int = 8880375
    const val EASY_WILL_P3_DUMMY_2: Int = 8880379
    @JvmField
    val EASY_WILL_P1_HP: Long = BossHpCuts.cut("Will", "Easy", 2_800_000_000_000L)
    @JvmField
    val EASY_WILL_P2_HP: Long = BossHpCuts.cut("Will", "Easy", 4_200_000_000_000L)
    @JvmField
    val EASY_WILL_P3_HP: Long = BossHpCuts.cut("Will", "Easy", 7_000_000_000_000L)
    const val WILL_EASY_FIELD_P1: Int = 450007850
    const val WILL_EASY_FIELD_P2: Int = 450007950
    const val WILL_EASY_FIELD_P3: Int = 450008050
    /** Index 0 Easy, 1 Normal, 2 Hard; then phase 1-3 (index 0-2). */
    @JvmField
    val WILL_FIELDS: Array<IntArray> = arrayOf(
        intArrayOf(WILL_EASY_FIELD_P1, WILL_EASY_FIELD_P2, WILL_EASY_FIELD_P3),
        intArrayOf(450008750, 450008850, 450008950),
        intArrayOf(450008150, 450008250, 450008350))
    @JvmField
    val WILL_MODE_NAMES: Array<String> = arrayOf("Easy", "Normal", "Hard")
    /** @return 0 Easy, 1 Normal, 2 Hard for a Will fight map, else -1 */
    @JvmStatic
    fun getWillMode(fieldId: Int): Int {
        for (m in WILL_FIELDS.indices) {
            for (f in WILL_FIELDS[m]) {
                if (f == fieldId) {
                    return m
                }
            }
        }
        return -1
    }
    /** @return 1-3 for a Will fight map, else 0 */
    @JvmStatic
    fun getWillPhase(fieldId: Int): Int {
        for (fields in WILL_FIELDS) {
            for (p in fields.indices) {
                if (fields[p] == fieldId) {
                    return p + 1
                }
            }
        }
        return 0
    }
    /** @return the map of the next phase of a Will fight (phase 1 -> 2 -> 3), else 0 */
    @JvmStatic
    fun getWillNextField(fieldId: Int): Int {
        for (fields in WILL_FIELDS) {
            for (p in 0 until fields.size - 1) {
                if (fields[p] == fieldId) {
                    return fields[p + 1]
                }
            }
        }
        return 0
    }
    /** Will's monsters by mode (0 Easy, 1 Normal, 2 Hard). */
    @JvmStatic
    fun willP1(mode: Int): Int = intArrayOf(EASY_REAL_WILL_P1, REAL_WILL_P1, HARD_REAL_WILL_P1)[mode]

    @JvmStatic
    fun willBlueP1(mode: Int): Int = intArrayOf(EASY_BLUE_WILL_P1, BLUE_WILL_P1, HARD_BLUE_WILL_P1)[mode]

    @JvmStatic
    fun willPurpleP1(mode: Int): Int = intArrayOf(EASY_PURPLE_WILL_P1, PURPLE_WILL_P1, HARD_PURPLE_WILL_P1)[mode]

    @JvmStatic
    fun willP2(mode: Int): Int = intArrayOf(EASY_WILL_P2, WILL_P2, HARD_WILL_P2)[mode]

    @JvmStatic
    fun willP3(mode: Int): Int = intArrayOf(EASY_WILL_P3, WILL_P3, HARD_WILL_P3)[mode]
    /** The invisible helper monsters of a phase (1-3): dummy 1 (attacks from the sky) and dummy 2 (bullets). */
    @JvmStatic
    fun willDummy(mode: Int, phase: Int, which: Int): Int {
        val d = arrayOf(
            arrayOf(
                intArrayOf(EASY_WILL_P1_DUMMY_1, EASY_WILL_P1_DUMMY_2),
                intArrayOf(EASY_WILL_P2_DUMMY_1, EASY_WILL_P2_DUMMY_2),
                intArrayOf(EASY_WILL_P3_DUMMY_1, EASY_WILL_P3_DUMMY_2)
            ),
            arrayOf(
                intArrayOf(WILL_P1_DUMMY_1, WILL_P1_DUMMY_2),
                intArrayOf(WILL_P2_DUMMY_1, WILL_P2_DUMMY_2),
                intArrayOf(WILL_P3_DUMMY_1, WILL_P3_DUMMY_2)
            ),
            arrayOf(
                intArrayOf(HARD_WILL_P1_DUMMY_1, HARD_WILL_P1_DUMMY_2),
                intArrayOf(HARD_WILL_P2_DUMMY_1, HARD_WILL_P2_DUMMY_2),
                intArrayOf(HARD_WILL_P3_DUMMY_1, HARD_WILL_P3_DUMMY_2)
            )
        )
        return d[mode][phase - 1][which - 1]
    }

    @JvmStatic
    fun willHp(mode: Int, phase: Int): Long {
        val hp = arrayOf(
            longArrayOf(EASY_WILL_P1_HP, EASY_WILL_P2_HP, EASY_WILL_P3_HP),
            longArrayOf(WILL_P1_HP, WILL_P2_HP, WILL_P3_HP),
            longArrayOf(HARD_WILL_P1_HP, HARD_WILL_P2_HP, HARD_WILL_P3_HP)
        )
        return hp[mode][phase - 1]
    }

    const val BEHOLDERS_EYE_BLUE: Int = 8880305
    const val BEHOLDERS_EYE_PURPLE: Int = 8880307

    const val WILL_P2_MOONLIGHT_TIME: Long = 7000 // moonlight lifts the phase 2 healing block for 7 s
    const val WILL_MOONLIGHT_STEP: Int = 5
    const val WILL_WEB_CLEANSE_WINDOW_MS: Long = 1000
    const val WILL_WEB_CLEANSES_PER_USE: Int = 2
    const val WILL_WEB_INTERVAL_MS: Long = 6700
    const val WILL_WEB_START_COUNT: Int = 35
    const val WILL_MOONLIGHT_PERIOD_MS: Int = 1100
    @JvmField
    val WILL_MOONLIGHT_COST: IntArray = intArrayOf(45, 40, 25)
    @JvmField
    val WILL_MOONLIGHT_COOLDOWN_MS: IntArray = intArrayOf(0, 7000, 5000)

    @JvmStatic
    fun willMoonlightCost(phase: Int): Int = WILL_MOONLIGHT_COST[maxOf(1, minOf(3, phase)) - 1]

    @JvmStatic
    fun willMoonlightCooldownMs(phase: Int): Int = WILL_MOONLIGHT_COOLDOWN_MS[maxOf(1, minOf(3, phase)) - 1]

    const val WILL_FIELD_P1: Int = 450008750
    const val WILL_FIELD_P2: Int = 450008850
    const val WILL_FIELD_P3: Int = 450008950

    const val WILL_HARD_FIELD_P1: Int = 450008150
    const val WILL_HARD_FIELD_P2: Int = 450008250
    const val WILL_HARD_FIELD_P3: Int = 450008350

    const val WILL_FIELD_SAFE_KEY: String = "safe"
    const val WILL_FIELD_FAIL_KEY: String = "fail"
    const val WILL_FIELD_P1_HIT_OA_KEY: String = "oaCd"
    const val WILL_FIELD_P2_REFLECTED: String = "reflected"

    const val WILL_INFECTION_DAMAGE_CHECK_TIME: Int = 7 // seconds
    const val WILL_INFECTION_INITIAL_DELAY: Int = 2000 // millis
    const val WILL_INFECTION_DELAY: Int = 1000 // millis
    const val WILL_INFECTION_TIME: Int = 15 // seconds
    // Verus Hilla -----------------------------------------------------------------------------------------------------
    const val VERUS_HILLA: Int = 8880450 // Normal (BossParty.img clear mob); 8880405 is the old Normal set
    @JvmField
    val VERUS_HILLA_HP: Long = BossHpCuts.cut("Verus Hilla", "Normal", 89_250_000_000_000L) // Normal, maplestorywiki.net (GMS)
    const val VERUS_HILLA_HARD: Int = 8880410
    @JvmField
    val VERUS_HILLA_HARD_HP: Long = BossHpCuts.cut("Verus Hilla", "Hard", 178_500_000_000_000L) // maplestorywiki.net (GMS)
    const val VERUS_HILLA_FIELD: Int = 450010930 // Normal, Map.wz fieldScript JinHillah
    const val VERUS_HILLA_HARD_FIELD: Int = 450010500 // Hard, Map.wz fieldScript JinHillah
    /** Instance property marking a Hard fight (Verus Hilla: the entry portal's Normal also uses the Hard map). */
    const val HARD_MODE_KEY: String = "hardMode"
    //  Kalos the Guardian (Karote: Summit) -------------------------------------------------------------------------
    // Index 0 Easy, 1 Normal, 2 Chaos, 3 Extreme. Level 265, 30 minutes, death count 8 (maplestorywiki.net, GMS).
    const val KALOS_MODE_KEY: String = "kalosMode"
    const val KALOS_LOBBY: Int = 410005005
    @JvmField
    val KALOS_MODE_NAMES: Array<String> = arrayOf("Easy", "Normal", "Chaos", "Extreme")
    @JvmField
    val KALOS_P1_FIELDS: IntArray = intArrayOf(410006220, 410006020, 410006320, 410006420)
    @JvmField
    val KALOS_P2_FIELDS: IntArray = intArrayOf(410006260, 410006060, 410006360, 410006460)
    @JvmField
    val KALOS_REWARD_FIELDS: IntArray = intArrayOf(410006280, 410006080, 410006380, 410006480)
    @JvmField
    val KALOS_P1: IntArray = intArrayOf(8881010, 8880800, 8881030, 8881050)
    // phase 1: the hidden Kalos beside him; the structures fire as this mob, so it has to be on the field
    @JvmField
    val KALOS_P1_STRUCTURES: IntArray = intArrayOf(8881011, 8880801, 8881031, 8881051)
    @JvmField
    val KALOS_P1_REVIVE: IntArray = intArrayOf(8881020, 8880811, 8881040, 8881060)
    // phase 2: the body holds the HP (and the bar); its four forms (wings, armguard) take the hits for it
    @JvmField
    val KALOS_P2_BODY: IntArray = intArrayOf(8881012, 8880802, 8881032, 8881052)
    @JvmField
    val KALOS_P2_FIRST_FORM: IntArray = intArrayOf(8881013, 8880803, 8881033, 8881053) // then +1, +2, +3
    // the forms' MobSkill 268 (levels 4, 2, 6, 2) multipleStrike attack1 refMobID: the Frenzy's hidden attacker, on the
    // field through phase 2 as the hidden Kalos is in phase 1
    @JvmField
    val KALOS_P2_FRENZY_MOB: IntArray = intArrayOf(8881017, 8880807, 8881037, 8880807)
    @JvmField
    val KALOS_CHEST: IntArray = intArrayOf(8881018, 8880808, 8881038, 8881058)
    @JvmField
    val KALOS_P1_HP: LongArray = BossHpCuts.cut("Kalos", KALOS_MODE_NAMES, longArrayOf(
        94_500_000_000_000L,
        336_000_000_000_000L,
        1_066_000_000_000_000L,
        5_798_000_000_000_000L))
    @JvmField
    val KALOS_P2_HP: LongArray = BossHpCuts.cut("Kalos", KALOS_MODE_NAMES, longArrayOf(
        262_500_000_000_000L,
        720_000_000_000_000L,
        4_060_000_000_000_000L,
        15_498_000_000_000_000L))
    const val KALOS_REQ_LEVEL: Int = 265
    //  Kaling (Shangri-La: Four Seasons Pavilion) -----------------------------------------------------------------
    // Index 0 Easy, 1 Normal, 2 Hard, 3 Extreme. Level 275, 30 minutes, Willpower 1000 (maplestorywiki.net, GMS).
    const val KALING_MODE_KEY: String = "kalingMode"
    const val KALING_LOBBY: Int = 410007025
    @JvmField
    val KALING_MODE_NAMES: Array<String> = arrayOf("Easy", "Normal", "Hard", "Extreme")
    // stages: 0 Qiongqi (Spring), 1 Taowu (Summer), 2 Hundun (Autumn), 3 Kaling, 4 Frenzied Kaling, 5 treasure
    @JvmField
    val KALING_FIELDS: Array<IntArray> = arrayOf(
        intArrayOf(410008040, 410008080, 410008120, 410008160, 410008200, 410008220),
        intArrayOf(410007140, 410007180, 410007220, 410007260, 410007300, 410007320),
        intArrayOf(410008340, 410008380, 410008420, 410008460, 410008500, 410008520),
        intArrayOf(410008640, 410008680, 410008720, 410008760, 410008800, 410008820))
    // first mob id of each difficulty: Qiongqi +0, Taowu +1, Hundun +2, Kaling +7, Death-Gripped Perils +9..+11,
    // Frenzied Kaling +12, Peace Blooms Again (treasure) +15
    @JvmField
    val KALING_BASE: IntArray = intArrayOf(8880900, 8880830, 8880930, 8880960)
    const val KALING_P2: Int = 7
    const val KALING_DEATH_GRIPPED: Int = 9
    const val KALING_FRENZIED: Int = 12
    const val KALING_CHEST: Int = 15
    @JvmField
    val KALING_PERIL_HP: LongArray = BossHpCuts.cut("Kaling", KALING_MODE_NAMES, longArrayOf(96_600_000_000_000L, 399_000_000_000_000L, 920_000_000_000_000L, 6_018_000_000_000_000L))
    @JvmField
    val KALING_P2_HP: LongArray = BossHpCuts.cut("Kaling", KALING_MODE_NAMES, longArrayOf(
        105_000_000_000_000L,
        468_000_000_000_000L,
        1_404_000_000_000_000L,
        6_930_000_000_000_000L))
    @JvmField
    val KALING_P3_HP: LongArray = BossHpCuts.cut("Kaling", KALING_MODE_NAMES, longArrayOf(
        73_750_000_000_000L,
        313_200_000_000_000L,
        1_179_000_000_000_000L,
        4_404_600_000_000_000L))
    @JvmField
    val KALING_DEATH_GRIPPED_HP: LongArray = BossHpCuts.cut("Kaling", KALING_MODE_NAMES, longArrayOf(
        63_200_000_000_000L,
        270_700_000_000_000L,
        1_360_000_000_000_000L,
        3_523_900_000_000_000L))
    const val KALING_REQ_LEVEL: Int = 275
    //  First Adversary (Fate's Battleground: From Whence Will Flows) ---------------------------------------------
    // Index 0 Easy, 1 Normal, 2 Hard, 3 Extreme. Level 270, 30 minutes, 1-3 players, Adversarial Will 1000 per
    // player, 200 a death (maplestorywiki.net, GMS; HP marked as estimates there).
    const val ADVERSARY_MODE_KEY: String = "adversaryMode"
    const val ADVERSARY_LOBBY: Int = 410007019
    @JvmField
    val ADVERSARY_MODE_NAMES: Array<String> = arrayOf("Easy", "Normal", "Hard", "Extreme")
    @JvmField
    val ADVERSARY_FIELD_BASE: IntArray = intArrayOf(410020000, 410021000, 410022000, 410023000) // +100/+300/+500, +600
    // Adversary's Valor +0, Adversary's Conviction +5, First Adversary +10, World Heart (treasure) +15
    @JvmField
    val ADVERSARY_BASE: IntArray = intArrayOf(8881700, 8881730, 8881760, 8881790)
    @JvmField
    val ADVERSARY_HP: Array<LongArray> = BossHpCuts.cut("First Adversary", ADVERSARY_MODE_NAMES, arrayOf(
        longArrayOf(171_000_000_000_000L, 171_000_000_000_000L, 228_000_000_000_000L),
        longArrayOf(495_000_000_000_000L, 495_000_000_000_000L, 660_000_000_000_000L),
        longArrayOf(3_135_000_000_000_000L, 3_135_000_000_000_000L, 4_180_000_000_000_000L),
        longArrayOf(9_655_000_000_000_000L, 9_655_000_000_000_000L, 12_870_000_000_000_000L)))
    const val ADVERSARY_REQ_LEVEL: Int = 270
    //  Limbo (Carcion: Temple of Tears) -----------------------------------------------------------------------------
    // Index 0 Normal, 1 Hard. Level 285, 30 minutes, 1-3 players, no death count (Erosion) (maplestorywiki.net, GMS).
    const val LIMBO_MODE_KEY: String = "limboMode"
    const val LIMBO_LOBBY: Int = 410007601
    @JvmField
    val LIMBO_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard")
    @JvmField
    val LIMBO_FIELD_BASE: IntArray = intArrayOf(410009000, 410011000) // +100, +300, +500, +700, treasure +800
    // Specter A +0, B +2, Test Subject AB +6 (phase 1 HP), Specter C +13, D +15, Limbo Enlightened by Dark Truth +20,
    // by Light Truth +25, by Truth +32 (phase 3 HP), Paradoxical Truth (treasure) +34, Test Subject CD +35 (phase 2 HP)
    @JvmField
    val LIMBO_BASE: IntArray = intArrayOf(8881300, 8881350)
    @JvmField
    val LIMBO_P1_HP: LongArray = BossHpCuts.cut("Limbo", LIMBO_MODE_NAMES, longArrayOf(1_944_000_000_000_000L, 3_774_000_000_000_000L))
    @JvmField
    val LIMBO_P2_HALF_HP: LongArray = BossHpCuts.cut("Limbo", LIMBO_MODE_NAMES, longArrayOf(972_000_000_000_000L, 1_887_000_000_000_000L))
    @JvmField
    val LIMBO_P3_HP: LongArray = BossHpCuts.cut("Limbo", LIMBO_MODE_NAMES, longArrayOf(2_592_000_000_000_000L, 4_884_000_000_000_000L))
    const val LIMBO_REQ_LEVEL: Int = 285
    //  Baldrix (Tallahart: Phantasmal Night Sanctum) ----------------------------------------------------------------
    // Index 0 Normal, 1 Hard. Level 290, 30 minutes, 1-3 players, shared Magic gauge (a death adds 200/100/70 by
    // party size, 1000 fails) (maplestorywiki.net, GMS).
    const val BALDRIX_MODE_KEY: String = "baldrixMode"
    const val BALDRIX_LOBBY: Int = 410013608
    @JvmField
    val BALDRIX_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard")
    // phase 1, phase 2, phase 3, treasure; phase 1 is Hallowed Sanctuary (fieldType 411, GMS v272), Beyond Grace and Hostile Sanctum next to it are Sleipnir's and the Ancient God's rooms
    @JvmField
    val BALDRIX_FIELDS: Array<IntArray> = arrayOf(
        intArrayOf(410014100, 410014500, 410014900, 410015000),
        intArrayOf(410015200, 410015600, 410016000, 410016100))
    // Baldrix +1, Magic-assimilating Baldrix +14 (HP only, no body) fought as +15 (Mob.wz HpLinkMob +14; PatternSystem.img
    // bossData/baldrix mobCustomMassiveHP 2phase A), Godslayer Baldrix +21, Concentrated Magical Essence (treasure) +24
    @JvmField
    val BALDRIX_BASE: IntArray = intArrayOf(8881600, 8881650)
    @JvmField
    val BALDRIX_HP: Array<LongArray> = BossHpCuts.cut("Baldrix", BALDRIX_MODE_NAMES, arrayOf(
        longArrayOf(2_379_000_000_000_000L, 2_531_000_000_000_000L, 4_145_000_000_000_000L),
        longArrayOf(5_340_000_000_000_000L, 5_688_000_000_000_000L, 9_072_000_000_000_000L)))
    const val BALDRIX_REQ_LEVEL: Int = 290
    //  Malefic Star (Dark Sea: Temple of the Radiant Star) ---------------------------------------------------------
    // Index 0 Normal, 1 Hard (BossParty.img 37). Level 280, 30 minutes, 1-3 players, death count 5, one clear a week
    // (maplestorywiki.net, GMS). One HP for three phases (80% / 40%); the party moves between the Banquet Hall
    // (reality) and the Unglamoured Ruins (illusion) every 220 seconds.
    const val MALEFIC_MODE_KEY: String = "maleficMode"
    const val MALEFIC_LOBBY: Int = 410007670
    @JvmField
    val MALEFIC_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard")
    // reality, illusion, reward (Illusion's Rest)
    @JvmField
    val MALEFIC_FIELDS: Array<IntArray> = arrayOf(intArrayOf(410025100, 410025200, 410025300), intArrayOf(410026100, 410026200, 410026300))
    // Malefic Star +0, Crooked Scale (reward) +4
    @JvmField
    val MALEFIC_BASE: IntArray = intArrayOf(8881900, 8881950)
    const val MALEFIC_CHEST: Int = 4
    @JvmField
    val MALEFIC_HP: LongArray = BossHpCuts.cut("Malefic Star", MALEFIC_MODE_NAMES, longArrayOf(3_288_000_000_000_000L, 14_740_000_000_000_000L))
    const val MALEFIC_REQ_LEVEL: Int = 280
    //  Jupiter (Geardock: Forge Entrance) --------------------------------------------------------------------------
    // Index 0 Normal, 1 Hard (BossParty.img 38). Level 295, 30 minutes, 1-3 players, one clear a week
    // (maplestorywiki.net, GMS). One map with three areas (Jupiter above, the Alchemical Entity below, the merged
    // forms in the middle); one HP pool (holder +0), phases at 79.9% and 49.9%.
    const val JUPITER_MODE_KEY: String = "jupiterMode"
    const val JUPITER_LOBBY: Int = 410013709
    @JvmField
    val JUPITER_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard")
    // fight, reward (Silent Forge)
    @JvmField
    val JUPITER_FIELDS: Array<IntArray> = arrayOf(intArrayOf(410027100, 410027200), intArrayOf(410028100, 410028200))
    // HP holder +0, Jupiter +1, Alchemical Entity +4, Auspicious Jupiter +6, Balanced Jupiter +9, Ruinous Jupiter +11,
    // Alchemical Remnant (reward) +13
    @JvmField
    val JUPITER_BASE: IntArray = intArrayOf(8882000, 8882050)
    const val JUPITER_CHEST: Int = 13
    // total 10,266 / 49,400 trillion, held by one mob (the three parts are only summed)
    @JvmField
    val JUPITER_HP: Array<LongArray> = BossHpCuts.cut("Jupiter", JUPITER_MODE_NAMES, arrayOf(
        longArrayOf(3_079_800_000_000_000L, 3_079_800_000_000_000L, 4_106_400_000_000_000L),
        longArrayOf(14_820_000_000_000_000L, 14_820_000_000_000_000L, 19_760_000_000_000_000L)))
    const val JUPITER_REQ_LEVEL: Int = 295
    //  Kai (Nexus Tower Delta 3: Elevator No. 14) ------------------------------------------------------------------
    // Index 0 Normal, 1 Hard. GMS v272 ("Returning Boss: Kai", BossParty.img 36) has Normal only: level 235, solo
    // only, 20 minutes, death count 10, one clear a week, and Kai (Normal) HP cut by ~90.4% (boss-hp-cuts.tsv). The
    // Hard numbers stay for the Hard field data; the entry menu offers the first KAI_OPEN_MODES modes.
    const val KAI_MODE_KEY: String = "kaiMode"
    const val KAI_LOBBY: Int = 993277350
    @JvmField
    val KAI_MODE_NAMES: Array<String> = arrayOf("Normal", "Hard")
    const val KAI_OPEN_MODES: Int = 1
    @JvmField
    val KAI_REQ_LEVEL: IntArray = intArrayOf(235, 280)
    const val KAI_DEATH_COUNT: Int = 10 // 5 before v272
    // fight (Fl. 88 Private Hall), reward (Top Floor Terrace)
    @JvmField
    val KAI_FIELDS: Array<IntArray> = arrayOf(intArrayOf(993277600, 993277800), intArrayOf(993278200, 993278400))
    // Kai +0, Transcended Kai +4, Chrono Module Type-F (reward) +8
    @JvmField
    val KAI_BASE: IntArray = intArrayOf(8881860, 8881870)
    const val KAI_CHEST: Int = 8
    // each phase; Normal is the old 63T less the v272 cut (6,048,000,000,000, from the notes' ~90.4%, no exact GMS figure)
    @JvmField
    val KAI_HP: LongArray = longArrayOf(BossHpCuts.cut("Kai", "Normal", 63_000_000_000_000L), 241_500_000_000_000L)

    // v272: clearing Kai pays no items or mesos (only the Challenger World and Item Burning Plus missions count it)
    @JvmStatic
    fun chestsOf(bases: IntArray, offset: Int): IntArray {
        val res = IntArray(bases.size)
        for (i in bases.indices) {
            res[i] = bases[i] + offset
        }
        return res
    }
    /** The difficulty of a fight whose maps all lie in base .. base + 999, or -1. */
    @JvmStatic
    fun modeByFieldBase(bases: IntArray, fieldId: Int): Int {
        for (i in bases.indices) {
            if (fieldId >= bases[i] && fieldId < bases[i] + 1000) {
                return i
            }
        }
        return -1
    }
    /** {difficulty, stage} of a Kaling field, or null. */
    @JvmStatic
    fun getKalingStage(fieldId: Int): IntArray? {
        for (m in 0 until 4) {
            for (s in 0 until 6) {
                if (KALING_FIELDS[m][s] == fieldId) {
                    return intArrayOf(m, s)
                }
            }
        }
        return null
    }

    @JvmStatic
    fun getKalingChests(): IntArray {
        val res = IntArray(4)
        for (m in 0 until 4) {
            res[m] = KALING_BASE[m] + KALING_CHEST
        }
        return res
    }
    /** The Kalos difficulty (0-3) of a Kalos field, or -1. */
    @JvmStatic
    fun getKalosMode(fieldId: Int): Int {
        for (i in 0 until 4) {
            if (KALOS_P1_FIELDS[i] == fieldId || KALOS_P2_FIELDS[i] == fieldId || KALOS_REWARD_FIELDS[i] == fieldId) {
                return i
            }
        }
        return -1
    }

    @JvmStatic
    fun isP2Will(templateId: Int): Boolean = templateId == WILL_P2 || templateId == HARD_WILL_P2
    // Gloom -----------------------------------------------------------------------------------------------------------
    const val GLOOM: Int = 8644650
    const val GLOOM_FIELD: Int = 450009400
    @JvmField
    val GLOOM_HP: Long = BossHpCuts.cut("Gloom", "Normal", 25_410_000_000_000L) // maplestorywiki.net (GMS)

    const val GLOOM_HARD: Int = 8644655 // Chaos Gloom (its illusions are 8644656/8644657)
    const val GLOOM_HARD_FIELD: Int = 450009450
    @JvmField
    val GLOOM_HARD_HP: Long = BossHpCuts.cut("Gloom", "Chaos", 127_050_000_000_000L) // maplestorywiki.net (GMS)
    const val GLOOM_TENTACLE: Int = 8644658 // Needs to be spawned otherwise tentacle attack won't do
    //Not sure if this is right ID
    const val GLOOM_CHAOS: Int = 9210046
    // Darknell --------------------------------------------------------------------------------------------------------
    const val DARKNELL_FIELD: Int = 450012210 // GMS v271 Normal (Hard: 450012600)
    const val DARKNELL_NORMAL: Int = 8645009
    @JvmField
    val DARKNELL_HP: Long = BossHpCuts.cut("Darknell", "Normal", 26_250_000_000_000L) // maplestorywiki.net (GMS)

    const val DARKNELL_HARD_FIELD: Int = 450012600
    @JvmField
    val DARKNELL_HARD_HP: Long = BossHpCuts.cut("Darknell", "Hard", 157_500_000_000_000L) // maplestorywiki.net (GMS)
    const val DARKNELL_HARD: Int = 8645066
    const val DARKNELL_BEAM: Int = 8645068
    // Black Mage ------------------------------------------------------------------------------------------------------
    const val GENESIS_CRUX: Int = 8880518
    // Seren ------------------------------------------------------------------------------------------------------
    const val CHOSEN_SEREN_TREASURE_CHEST: Int = 8880615
    // Gigatoad ------------------------------------------------------------------------------------------------------
    const val GIGATOAD: Int = 9601327
    const val FRENZIED_GIGATOAD: Int = 9601328
    // OMNI_CLN ------------------------------------------------------------------------------------------------------
    const val OMNI_CLN: Int = 8880200
    // Julieta ------------------------------------------------------------------------------------------------------
    const val JULIETA_BOX: Int = 9402282
    // Official HP ----------------------------------------------------------------------------------------------------
    /**
     * Boss parts whose HP in this client's data differs from the official servers (maplestorywiki.net and
     * strategywiki.org, GMS). Applied when the mob is created (MobData#getMobDeepCopyById), so every way it spawns
     * (scripts, reactors, the map itself) gets it; a script that passes its own HP still overrides it.
     */
    @JvmField
    val OFFICIAL_MAX_HP: MutableMap<Int, Long> = HashMap<Int, Long>()

    init {
        // Chaos Zakum: body 84b, each arm 10.5b (the data has 2.1b)
        OFFICIAL_MAX_HP[8800102] = BossHpCuts.cut("Zakum", "Chaos", 84_000_000_000L)
        for (arm in 8800103..8800110) {
            OFFICIAL_MAX_HP[arm] = BossHpCuts.cut("Zakum", "Chaos", 10_500_000_000L)
        }
        // Chaos Horntail: every part has twice the HP in the data (heads 3.3b, middle head 3.9b, hands 2.3b,
        // wings 2.7b, legs 1.3b, tail 900m), the preliminary heads too; Horntail itself holds the parts' total (20b)
        OFFICIAL_MAX_HP[8810100] = 3_300_000_000L
        OFFICIAL_MAX_HP[8810101] = 3_300_000_000L
        OFFICIAL_MAX_HP[8810102] = 3_300_000_000L
        OFFICIAL_MAX_HP[8810103] = 3_900_000_000L
        OFFICIAL_MAX_HP[8810104] = 3_300_000_000L
        OFFICIAL_MAX_HP[8810105] = 2_300_000_000L
        OFFICIAL_MAX_HP[8810106] = 2_300_000_000L
        OFFICIAL_MAX_HP[8810107] = 2_700_000_000L
        OFFICIAL_MAX_HP[8810108] = 1_300_000_000L
        OFFICIAL_MAX_HP[8810109] = 900_000_000L
        OFFICIAL_MAX_HP[8810118] = 20_000_000_000L
        OFFICIAL_MAX_HP[8810122] = 20_000_000_000L
        // Papulatus Normal: the data's finalmaxHP is 16.6b on both bodies (maxHP is the 2.1b cap), split 75/25 like Chaos
        // (clock 12.45b, Papulatus 4.15b). Chaos: 504b in the data, clock 378b + Papulatus 126b, then the v272 cut.
        OFFICIAL_MAX_HP[PAPULATUS_NORMAL_P1] = PAPULATUS_NORMAL_CLOCK_HP
        OFFICIAL_MAX_HP[PAPULATUS_NORMAL_P2] = PAPULATUS_NORMAL_HP
        OFFICIAL_MAX_HP[8500021] = BossHpCuts.cut("Papulatus", "Chaos", 378_000_000_000L)
        OFFICIAL_MAX_HP[8500022] = BossHpCuts.cut("Papulatus", "Chaos", 126_000_000_000L)
        // Von Leon Normal: 6.3b (finalmaxHP in the data, the same)
        OFFICIAL_MAX_HP[VON_LEON_NORMAL] = 6_300_000_000L
        OFFICIAL_MAX_HP[VON_LEON_HARD] = VON_LEON_HARD_HP // Hard Von Leon (finalmaxHP in the data, the same)
        // Princess No (Normal): 500b (the data has 200b)
        OFFICIAL_MAX_HP[9450022] = 500_000_000_000L
        // Normal Arkarium: 12.6b (finalmaxHP in the data, the same; Easy is 2.1b); set on the mob itself so every way it spawns gets it, not only the altar's script
        OFFICIAL_MAX_HP[ARKARIUM_NORMAL] = ARKARIUM_NORMAL_HP
    }
    /**
     * @return the official max HP of a boss part whose client data differs, or 0 to keep the data's
     */
    @JvmStatic
    fun getOfficialMaxHp(templateId: Int): Long = OFFICIAL_MAX_HP.getOrDefault(templateId, 0L)
    // content rates moved here from their helpers (this server's values)
    /** Pierre: % chance a hat spawns in his pattern */
    const val PIERRE_HAT_SPAWN_CHANCE: Int = 75
}
