package net.swordie.ms.constants

import net.swordie.ms.client.partyquests.towerofoz.OzPillType
import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import net.swordie.ms.util.container.Tuple

/** Tower of Oz: the floors, their rewards, the pills and the slot costs. */
object OzConstants {


    const val BROKEN_BOX_PIECES_FROM_RING: Int = 3
    const val OZ_POINTS_FROM_POUCH_MIN: Int = 25
    const val OZ_POINTS_FROM_POUCH_MAX: Int = 125
    const val CLEVER_LADY_HOTLINE: Int = 2432461
    const val MAX_FLOORS_PER_DAY: Int = 200
    const val MAX_PILL_SLOTS: Int = 5
    const val START_TIME: Int = 20 * 60 // GMS v272: a run's timer starts at 1,200,000 ms
    const val OZ_LOBBY: Int = 992_000_000
    /** floor n's map is OZ_LOBBY + n * FLOOR_FIELD_STEP */
    const val FLOOR_FIELD_STEP: Int = 1_000
    /** 14F's FPS room, a sub-map of the floor */
    const val F14_FPS_FIELD: Int = 992_014_001

    @JvmField
    val PILLS: Map<Int, OzPillType> = mapOf(
            2432438 to OzPillType.Prescription_ReallyNotVeryStupidAtAll, //  Prescription Really Not Very Stupid At All Pill)
            2432439 to OzPillType.Prescription_LessStupid, //  Prescription Less Stupid Pill)
            2432440 to OzPillType.Prescription_KindaStupid, //  Prescription Kinda Stupid Pill)
            2432441 to OzPillType.Prescription_PrettyStupid, //  Prescription Pretty Stupid Pill)
            2432442 to OzPillType.Prescription_PantsOnHeadStupid, //  Prescription Pants-On-Head Stupid Pill)
            2432443 to OzPillType.Generic_ReallyNotVeryStupidAtAll, //  Generic Really Not Very Stupid At All Pill)
            2432444 to OzPillType.Generic_LessStupid, //  Generic Less Stupid Pill)
            2432445 to OzPillType.Generic_KindaStupid, //  Generic Kinda Stupid Pill)
            2432446 to OzPillType.Generic_PrettyStupid, //  Generic Pretty Stupid Pill)
            2432447 to OzPillType.Generic_PantsOnHeadStupid, //  Generic Pants-On-Head Stupid Pill)
    )

    @JvmField
    val UNLOCK_SLOT_COST: Map<Int, Int> = mapOf(
            1 to 0,
            2 to 8000,
            3 to 28000,
            4 to 55000,
            5 to 80000
    )

    val OZ_POINT_PER_FLOOR: Map<Int, Int> = mapOf(
            1 to     4,
            2 to    12,
            3 to    14,
            4 to    16,
            6 to    24,
            7 to    29,
            8 to    35,
            9 to    46,
            10 to   75,
            11 to   58,
            12 to   73,
            13 to   77,
            14 to   96,
            16 to  112,
            17 to  137,
            18 to  139,
            19 to  169,
            20 to  255,
            21 to  186,
            22 to  223,
            23 to  243,
            24 to  264,
            26 to  280,
            27 to  331,
            28 to  323,
            29 to  380,
            30 to  555,
            31 to  394,
            32 to  419,
            33 to  489,
            34 to  472,
            36 to  580,
            37 to  557,
            38 to  587,
            39 to  679,
            40 to  975,
            41 to  750,
            42 to  715,
            43 to  749,
            44 to  862,
            46 to  656,
            47 to  982,
            48 to 1024,
            49 to 1067,
            50 to 2020
    )


    const val ALICIAS_RING_BOX_1: Int = 2028263 // best
    const val ALICIAS_RING_BOX_2: Int = 2028264
    const val ALICIAS_RING_BOX_3: Int = 2028265
    const val ALICIAS_RING_BOX_4: Int = 2028266
    const val ALICIAS_RING_BOX_5: Int = 2028267
    const val ALICIAS_RING_BOX_6: Int = 2028268
    const val ALICIAS_RING_BOX_7: Int = 2028269
    const val ALICIAS_RING_BOX_8: Int = 2028270
    const val ALICIAS_RING_BOX_9: Int = 2028271
    const val ALICIAS_RING_BOX_10: Int = 2028272 // worst


    // Tower of Oz Medal of Honor
    const val TOWER_OF_OZ_MEDAL_OF_HONOR: Int = 2433840


    // Medals
    // Medals are dropped in the Rest floor (at a chance) and dropped by the bosses
    const val TOURIST_OF_OZ: Int = 1142686
    const val WEBMASTER: Int = 1142687
    const val CAMPER_OF_OZ: Int = 1142688
    const val HAVE_A_HEART: Int = 1142689
    const val TRAVELER_OF_OZ: Int = 1142690
    const val COURAGEOUS: Int = 1142691
    const val EXPERT_OF_OZ: Int = 1142692
    const val BRAINY: Int = 1142693
    const val MASTER_OF_OZ: Int = 1142694
    const val NO_PLACE_LIKE_HOME: Int = 1142695

    const val F5_MEDAL_DROP_RATE: Int = 90
    const val F15_MEDAL_DROP_RATE: Int = 70
    const val F25_MEDAL_DROP_RATE: Int = 60
    const val F35_MEDAL_DROP_RATE: Int = 50
    const val F45_MEDAL_DROP_RATE: Int = 50


    const val UNLOCKED_FLOOR: String = "UF" // Unlocked Floor #
    const val CURRENT_FLOOR: String = "CF" // Current Floor #
    const val MAX_TIME: String = "MT" // Max time allow
    const val DAMAGE_DEALT: String = "DmgDealt" // Amount of total damage dealt
    const val KILL_COUNT: String = "KillCount" // Amount of mobs killed
    const val KILLS_COUNTER: String = "Kills"
    const val ITEMS_LOOTED: String = "ItemsLooted" // Amount of items looted
    const val ITEMS_DROPPED: String = "ItemsDropped" // Amount of items dropped


    // Alicia's notices: floor goals and clears stay up 15 s, events 5 s (GMS)
    const val FLOOR_NOTICE_MS: Int = 15_000
    /** the floor timer record (42029) at a floor's start, and its timer type key */
    const val FLOOR_TIMER_START_MS: Int = 10_000_000
    const val FLOOR_TIMER_TYPE: Int = 1
    /** the clear line of 6F and 11F (a system line) and of 8F and 13F (Alicia's notice), again on every later kill */
    const val KILL_FLOOR_CLEAR_LINE: String = "You've eliminated 300 monsters. Move on to the next floor."
    const val F8_CLEAR_NOTICE: String = "You did it! You can head on down to the next floor."
    const val F13_CLEAR_NOTICE: String = "You got rid of the monsters. Take the exit portal on the far right to continue."
    const val EVENT_NOTICE_MS: Int = 5_000

    // The floor intros end with a teleport to the floor's first portal; a scene teleport lands this far above it (GMS)
    const val INTRO_PORTAL_ID: Int = 1
    const val INTRO_SCENE_TELEPORT_RISE: Int = 40
    // The intro's fades: the black alpha and the fade time
    const val INTRO_BLIND_ALPHA: Int = 200
    const val INTRO_BLIND_MS: Int = 800
    const val INTRO_DELAY_MS: Int = 1_000
    // Floors 1-5 (inferred): the 6-16 intro without Alicia's lines. Its direction off is what
    // makes the client build the Oz timer window on a 992 map (272 0x145f45ba0 -> 0x1454aaf80, which then sends USER_TIMER_REQ)
    const val EARLY_FLOOR_TITLE: String = "#fs40#B - {:02d} F"

    // F1
    const val F1_KILL_COUNT: Int = 100 // Ancient Slimes, or the Ancient King Slime once (GMS)
    const val ANCIENT_KING_SLIME: Int = 9309131

    // F2
    const val F2_CARD_BREAKER_ITEM_ID: Int = 2432448
    const val F2_CURRENT_CARD_COLOUR: String = "F2_CCC" // current card picked up by the instance.
    const val F2_CURRENT_CARD_NUMBER: String = "F2_CCN" // current card picked up by the instance.
    const val F2_SEALS_CLEARED: String = "F2_SC" // amount of seals that have been completed.

    const val BLUE_REACTOR: Int = 9260004
    const val YELLOW_REACTOR: Int = 9260005
    const val RED_REACTOR: Int = 9260006
    const val GREEN_REACTOR: Int = 9260007

    // F3
    const val F3_EGG: Int = 1000 // 1000 eggs collected.
    const val F3_EGG_PROP: String = "F3_Egg" // current amount of eggs collected.
    const val F3_ANCIENT_BLUE_TURTLE_EGG: Int = 4009237
    const val F3_ANCIENT_ORANGE_TURTLE_EGG: Int = 4009238
    const val ANCIENT_BLUE_TURTLE: Int = 9309042
    const val ANCIENT_ORANGE_TURTLE: Int = 9309043

    // F4
    const val F4_CUR_SIDE: String = "F4_Side" // current side the tower is leaning.
    const val F4_BALANCE_POINTS: String = "F4_BP" // current balance points.
    const val F4_BALANCE_POINTS_REQ: Int = 300
    const val F4_BALANCE_POINTS_PER_MOB: Int = 5

    // F5
    // Rest Floor

    // F6
    const val F6_KILL_COUNT: Int = 300
    const val F6_COUNTER: String = "Slimes"
    const val F6_KING_COUNTER: String = "King Slimes Eliminated"
    const val SLIME: Int = 9309001
    const val KING_SLIME: Int = 9309127
    const val KING_SLIME_MULTIPLIER: Int = 30
    const val KING_SLIME_LINE: String = "King Slime has appeared! It will vanish in 10 seconds."
    const val KING_SLIME_NOTICE: String = "King Slime has appeared somewhere on the map! Defeat it before it disappears!"
    // inferred from the GMS 272 6F log: the blue-line King Slime is back 30.5-30.6 s after the last one went, the
    // notice King Slime comes 15.4 s after the floor is entered and then every 30.2 s
    const val KING_SLIME_RETURN_MS: Long = 30_500
    const val KING_SLIME_TIMED_FIRST_MS: Long = 15_400
    const val KING_SLIME_TIMED_MS: Long = 30_200
    const val KING_SLIME_TICK_MS: Long = 200

    // F7
    // Jump Quest

    // F8
    const val F8_KILL_COUNT: Int = 100
    const val F8_COUNTER: String = "Volcano Bugs"

    // F9
    const val F9_ORDER: String = "F9_ORDER" // puzzle order.
    const val F9_CORRECT_PORTALS: String = "F9_CPORTALS" // amount of portals completed (fly hack check).

    // F10
    const val GIANT_SPIDER_TEMPLATE_ID: Int = 9309201
    const val GIANT_SPIDER_HP: Long = 50_000_000L

    // F11
    const val F11_KILL_COUNT: Int = 300
    const val F11_COUNTER: String = "Golems Eliminated"

    // F12
    // JumpQuest

    // F13
    const val F13_ROCK_HITS: String = "F13_RH" // Holds the amount of mobs have hit the rock.
    const val F13_MAX_ROCK_HITS: Int = 5
    const val F13_KILL_COUNT: Int = 80
    const val F13_COUNTER: String = "Monsters eliminated"

    const val BLUE_FLOWER_COW: Int = 9309048
    const val GREEN_FLOWER_COW: Int = 9309049
    const val WHITE_THORNY_BEAR: Int = 9309104
    const val BROWN_THORNY_BEAR: Int = 9309105
    /** GMS spawns the waves on the ground footholds 19-62 (x 0-3510), the mobs walk left to the stone */
    const val F13_WAVE_SIZE: Int = 15
    /** GMS: wave 2 came 21 s after event/start, waves 3-5 every 14-15 s after it */
    const val F13_FIRST_WAVE_GAP_MS: Int = 21_000
    const val F13_WAVE_INTERVAL_MS: Int = 15_000
    const val F13_WAVE_NOTICE_MS: Int = 10_000
    const val F13_LAST_BLUE_COWS: Int = 6
    const val F13_LAST_GREEN_COWS: Int = 5
    const val F13_LAST_WHITE_BEARS: Int = 4
    const val F13_LAST_BROWN_BEARS: Int = 10

    /** a floor's monster wave: template id to count, and Alicia's notice when it comes (null: none) */

    const val METEOR_GREEN_ATOM_EXECUTION_DELAY: Int = 1000
    const val METEOR_GREEN_ATOM_DAMAGE: Int = 50
    const val METEOR_GREEN_ATOM_VELOCITY: Int = 3
    const val METEOR_GREEN_ATOM_AMOUNT: Int = 10
    const val METEOR_GREEN_ATOM_PROP: Int = 40

    const val METEOR_BLUE_ATOM_EXECUTION_DELAY: Int = 1000
    const val METEOR_BLUE_ATOM_DAMAGE: Int = 95
    const val METEOR_BLUE_ATOM_VELOCITY: Int = 3
    const val METEOR_BLUE_ATOM_AMOUNT: Int = 8
    const val METEOR_BLUE_ATOM_PROP: Int = 40

    // F14
    const val YELLOW_MUSHROOM_BAT: Int = 9309116
    const val RED_MUSHROOM_BAT: Int = 9309117
    /** GMS's 15 bats of the FPS room, in groups on fixed points */
    /** 14F's clear room, where the exit portal to 15F is */
    const val F14_CLEAR_FIELD: Int = 992_014_002
    /** GMS warps to the clear room 2.2 s after the last bat */
    const val F14_CLEAR_WARP_MS: Int = 2_200
    const val F14_FREE_MISSES: Int = 3
    const val F14_MISS_STAGE_PENALTY_S: Int = 15
    const val F14_MISS_TOWER_PENALTY_S: Int = 30
    const val F14_TREMBLE_DELAY_MS: Int = 120
    const val F14_START_EFFECT: String = "killing/first/start"
    const val F14_MSG_EFFECT: String = "colossus/msg1"
    const val F14_EXIT_EFFECT: String = "colossus/exit"
    const val F14_MSG_UI: Int = 7
    const val F14_EXIT_UI: Int = 8
    const val F14_CLEAR_SOUND: String = "Party1/Clear"
    const val F14_CLEAR_SOUND_VOLUME: Int = 100
    const val F14_MISS_KEY: String = "missShot"
    const val F14_MISSION_SUCCESS: String = "mission=success"
    const val F14_STAGE_END: String = "F14_End" // the FPS room's own clock, ms since epoch
    const val F14_MISSES: String = "F14_Miss"
    const val F14_MISS_LINE: String = "You missed and hit the barrier!"
    const val F14_MISS_NOTICE: String = "Be careful! You missed %d time(s)! This barrier can only withstand up to %d missed shots!"
    const val F14_DAMAGE_LINE: String = "The barrier is damaged! Stage time down by %d sec and Clever Lady Hotline time down by %d sec."
    const val F14_DAMAGE_NOTICE: String = "Be careful! You missed %d shot(s)!  The Clever Lady Hotline time is reduced by %d seconds and you have %d second(s) remaining!"
    const val F14_CLEAR_NOTICE: String = "Great job! Now go through the exit on the right."

    // F15
    // Rest Floor

    // F16
    const val F16_KILL_COUNT: Int = 200
    const val F16_COUNTER: String = "Monsters Eliminated"

    // F17
    // JumpQuest

    // F18
    const val F18_COCONUT_GATHERED: String = "F18_CG" // Holds amount of Coconuts gathered.
    const val COCONUT_REQ: Int = 10
    const val COCONUT: Int = 2432476
    const val CLANG: Int = 9309006
    const val LORANG: Int = 9309007
    const val F18_MOB_HP: Long = 20_000_000L

    // F19
    // Jump Quest

    // F20
    const val TIN_WOODMAN: Int = 9309205
    const val TIN_WOODMAN_HP: Long = 50_000_000L

    // F21
    const val ELIZA: Int = 9309100
    const val ELIZA_HP: Long = 30_000_000L
    const val ELIZA_SPAWN_PROP: Int = 3

    // F22
    // JumpQuest

    // F23

    // F24
    // Music Floor

    // F25
    // Rest Floor

    // F26
    const val ORANGE_SLIME_LIQUID: Int = 4009236
    const val ORANGE_SLIME_LIQUID_REQ: Int = 10
    const val ORANGE_ANCIENT_SLIME: Int = 9309035
    const val SPAWNED_PER_ALTAR: Int = 50
    const val F26_KILL_COUNT: Int = 500

    // F27
    // JumpQuest

    // F28
    const val F28_KILL_COUNT_BELLAMOA: String = "F28_KC_Bellamoa" // Holds amount of Bellamoa killed.
    const val F28_KILL_COUNT_PLEAD: String = "F28_KC_Plead" // Holds amount of Plead killed.
    const val BELLAMOA: Int = 9309014
    const val PLEAD: Int = 9309015
    const val F28_KILL_COUNT: Int = 20
    const val F28_MOBS_SPAWNED_PER_ACTIVATION: Int = 5

    // F29
    const val F29_CRYSTAL_REQ: String = "F29_CR" // Holds the amount of Red Sand Crystals required (is random between 4 & 7).
    const val RED_SAND_CRYSTAL: Int = 4034077
    const val RED_SAND_POWDER: Int = 4009232

    // F30
    const val COWARDLY_LION: Int = 9309200
    const val COWARDLY_LION_HP: Long = 90_000_000L
    const val F30_INITED: String = "F30_Inited" // Check if Floor30 has been initialised.

    // F31
    const val F31_KILL_COUNT: Int = 300
    const val BLUE_INSECTIVORE_SLIME: Int = 9309040
    const val YELLOW_INSECTIVORE_SLIME: Int = 9309041
    const val FAIRY: Int = 9309129
    const val FAIRY_HP: Long = 40_000_000L
    const val FAIRY_SPAWN_PROP: Int = 1

    // F32
    const val Y_POS: Int = -1100 // -400

    // F33
    const val DIRECTION_SIGN: Int = 9260000
    const val COUNTERCLOCKWISE_LABYRINTH_KEY: Int = 4009233
    const val CLOCKWISE_LABYRINTH_KEY: Int = 4009231
    const val KEYS_GIVEN_PER_TELEPORT: Int = 2

    // F34
    const val YELLOW_CURLY_COW: Int = 9309038
    const val PURPLE_CURLY_COW: Int = 9309039
    const val YELLOW_LEATHER: Int = 4009234
    const val PURPLE_LEATHER: Int = 4009235
    const val F34_ITEMS_LOOTED: Int = 10

    // F35
    // Rest Floor

    // F36
    const val F36_CUR_STAGE: String = "F36_CS" // Holds the current stage within Floor 36.
    const val F36_PATTERN: String = "F36_P" // Holds the correct pattern calculated by the server.
    const val F36_USER_PATTERN: String = "F36_UP" // Holds the pattern the user has entered.

    // F37
    const val F37_KILL_COUNT: Int = 150
    const val F37_MEERKAT_KILLS: String = "F37_MK" // Holds the kill count for that specific mob.
    const val F37_KIYO_KILLS: String = "F37_KK" // Holds the kill count for that specific mob.
    const val F37_SAND_RAT_KILLS: String = "F37_SRK" // Holds the kill count for that specific mob.
    const val F37_SCORPION_KILLS: String = "F37_SK" // Holds the kill count for that specific mob.
    const val MEERKAT: Int = 9309016
    const val KIYO: Int = 9309017
    const val SAND_RAT: Int = 9309018
    const val SCORPION: Int = 9309019

    // F38
    const val F38_CUR_MOB: String = "F38_CM" // holds the currently selected mob to be eliminated.
    const val F38_CUR_DARKNESS: String = "F38_CD" // Holds the current darkness level.
    const val F38_INITED: String = "F38_Inited" // Check if Floor38 has been initialised.
    const val DARKNESS_START_LEVEL: Int = 1000
    const val DARKNESS_DEC_PER_MOB: Int = 10
    const val F38_SWITCH_MOB_PROP: Int = 5

    const val PEACH_MONKEY: Int = 9309020
    const val GRIZZLY: Int = 9309021
    const val PANDA: Int = 9309022

    // F39
    const val F39_CUR_STAGE: String = "F39_CS"

    // F40
    const val SCARECROW: Int = 9309203
    const val SCARECROW_HP: Long = 35_000L

    // F41
    // JumpQuest

    // F42
    const val F42_BEETLE_KILLS: String = "F37_BK" // Holds the kill count for that specific mob.
    const val F42_DUAL_BEETLE_KILLS: String = "F37_DBK" // Holds the kill count for that specific mob.
    const val F42_HARP_KILLS: String = "F37_HK" // Holds the kill count for that specific mob.
    const val F42_BLOOD_HARP_KILLS: String = "F37_BHK" // Holds the kill count for that specific mob.
    const val BEETLE: Int = 9309023
    const val DUAL_BEETLE: Int = 9309024
    const val HARP: Int = 9309025
    const val BLOOD_HARP: Int = 9309026
    const val F42_KILL_COUNT: Int = 30
    // Also used in F42
    /*
    const val METEOR_GREEN_ATOM_EXECUTION_DELAY: Int = 1000
    const val METEOR_GREEN_ATOM_DAMAGE: Int = 50
    const val METEOR_GREEN_ATOM_VELOCITY: Int = 3
    const val METEOR_GREEN_ATOM_AMOUNT: Int = 10
    const val METEOR_GREEN_ATOM_PROP: Int = 40

    const val METEOR_BLUE_ATOM_EXECUTION_DELAY: Int = 1000
    const val METEOR_BLUE_ATOM_DAMAGE: Int = 95
    const val METEOR_BLUE_ATOM_VELOCITY: Int = 3
    const val METEOR_BLUE_ATOM_AMOUNT: Int = 8
    const val METEOR_BLUE_ATOM_PROP: Int = 40
    */

    // F43 - Not a Quiz. But Kill Mobs
    // JumpQuest

    // F44
    // JumpQuest

    // F45
    // Rest Floor

    // F46
    const val F46_KILL_COUNT: Int = 300

    // F47
    // JumpQuest

    // F48
    // JumpQuest

    // F49 - Not a Quiz. But Rest Floor
    // Rest Floor

    // F50 - Boss
    const val DOROTHY: Int = 9309207
    const val DOROTHY_HP: Long = BossConstants.DOROTHY_HP


    const val DOROTHY_METEOR_SMALL_ATOM_EXECUTION_DELAY: Int = 1000
    const val DOROTHY_METEOR_SMALL_ATOM_DAMAGE: Int = 30
    const val DOROTHY_METEOR_SMALL_ATOM_VELOCITY: Int = 8
    const val DOROTHY_METEOR_SMALL_ATOM_AMOUNT: Int = 5
    const val DOROTHY_METEOR_SMALL_ATOM_PROP: Int = 50

    const val DOROTHY_METEOR_MEDIUM_ATOM_EXECUTION_DELAY: Int = 1000
    const val DOROTHY_METEOR_MEDIUM_ATOM_DAMAGE: Int = 55
    const val DOROTHY_METEOR_MEDIUM_ATOM_VELOCITY: Int = 7
    const val DOROTHY_METEOR_MEDIUM_ATOM_AMOUNT: Int = 5
    const val DOROTHY_METEOR_MEDIUM_ATOM_PROP: Int = 50

    const val DOROTHY_METEOR_LARGE_ATOM_EXECUTION_DELAY: Int = 1000
    const val DOROTHY_METEOR_LARGE_ATOM_DAMAGE: Int = 95
    const val DOROTHY_METEOR_LARGE_ATOM_VELOCITY: Int = 5
    const val DOROTHY_METEOR_LARGE_ATOM_AMOUNT: Int = 8
    const val DOROTHY_METEOR_LARGE_ATOM_PROP: Int = 50

    /** a floor's monster wave: template id to count, and Alicia's notice when it comes (null: none) */
    data class OzWave(val mobs: Map<Int, Int>, val notice: String?)

    @JvmField
    val FAIRY_SPAWN_POS_LIST: List<Position> = listOf(
        Position(-1250, -630)
    )

    const val F14_START_EFFECT: String = "killing/first/start"
    const val F14_MSG_EFFECT: String = "colossus/msg1"
    const val F14_EXIT_EFFECT: String = "colossus/exit"
    const val F14_CLEAR_SOUND: String = "Party1/Clear"

    @JvmStatic
    fun getUnlockCost(slotNumber: Int): Int = UNLOCK_SLOT_COST.getOrDefault(slotNumber, 0)

    @JvmStatic
    fun getExpByFloor(floor: Int): Int =
        // random numbers atm
        (floor * 30_000) + Util.getRandom(150, 5530)

    private fun isTowerBoosterFloor(floor: Int): Boolean =
        floor == 7 || floor == 9 || floor == 10 || floor == 13 || floor == 18 || floor == 19 ||
            floor == 20 || floor == 28 || floor == 29 || floor == 30 || floor == 32 || floor == 33 ||
            floor == 38 || floor == 40 || floor == 47 || floor == 48 || floor == 49 || floor == 50

    @JvmStatic
    fun getOzPointsByFloor(floor: Int, towerBoostBonusR: Int): Int {
        var sum = 0
        for (i in 1..floor) {
            var ozPointByFloor = OZ_POINT_PER_FLOOR.getOrDefault(i, 0)
            if (towerBoostBonusR > 0 && isTowerBoosterFloor(i) && ozPointByFloor > 0) {
                ozPointByFloor += ((ozPointByFloor * towerBoostBonusR) / 100.0).toInt()
            }
            sum += ozPointByFloor
        }
        return sum
    }

    @JvmStatic
    fun getRewardItemByFloor(floor: Int): Int = when {
        floor <= 5 -> ALICIAS_RING_BOX_10
        floor <= 10 -> ALICIAS_RING_BOX_9
        floor <= 15 -> ALICIAS_RING_BOX_8
        floor <= 20 -> ALICIAS_RING_BOX_7
        floor <= 25 -> ALICIAS_RING_BOX_6
        floor <= 30 -> ALICIAS_RING_BOX_5
        floor <= 35 -> ALICIAS_RING_BOX_4
        floor <= 40 -> ALICIAS_RING_BOX_3
        floor <= 45 -> ALICIAS_RING_BOX_2
        floor <= 50 -> ALICIAS_RING_BOX_1
        else -> ALICIAS_RING_BOX_10
    }
    // F14 bat spots and the bats that come from them
    private val F14_SPOT_CENTRE: Position = Position(70, 35)
    private val F14_SPOT_CENTRE_LEFT: Position = Position(-40, 35)
    private val F14_SPOT_LOW_LEFT: Position = Position(-277, 335)
    private val F14_SPOT_LOW_FAR_LEFT: Position = Position(-400, 335)
    private val F14_SPOT_HIGH_RIGHT: Position = Position(290, -145)
    private val F14_SPOT_RIGHT: Position = Position(334, 155)
    private val F14_YELLOW_CENTRE: Tuple<Int, Position> = Tuple(YELLOW_MUSHROOM_BAT, F14_SPOT_CENTRE)
    private val F14_YELLOW_CENTRE_LEFT: Tuple<Int, Position> = Tuple(YELLOW_MUSHROOM_BAT, F14_SPOT_CENTRE_LEFT)
    private val F14_RED_LOW_LEFT: Tuple<Int, Position> = Tuple(RED_MUSHROOM_BAT, F14_SPOT_LOW_LEFT)
    private val F14_YELLOW_LOW_FAR_LEFT: Tuple<Int, Position> = Tuple(YELLOW_MUSHROOM_BAT, F14_SPOT_LOW_FAR_LEFT)
    private val F14_RED_HIGH_RIGHT: Tuple<Int, Position> = Tuple(RED_MUSHROOM_BAT, F14_SPOT_HIGH_RIGHT)
    private val F14_YELLOW_RIGHT: Tuple<Int, Position> = Tuple(YELLOW_MUSHROOM_BAT, F14_SPOT_RIGHT)

    @JvmField
    val F4_RIGHT_SIDE_RECT: Rect = Rect(Position(650, -500), Position(2000, 500))

    @JvmField
    val F13_SPAWN_ZONE: Rect = Rect(0, 260, 3510, 280)

    @JvmField
    val F14_BATS: List<Tuple<Int, Position>> = listOf( F14_YELLOW_CENTRE, F14_YELLOW_CENTRE, F14_YELLOW_CENTRE_LEFT, F14_YELLOW_CENTRE_LEFT, F14_YELLOW_CENTRE_LEFT, F14_RED_LOW_LEFT, F14_RED_LOW_LEFT, F14_YELLOW_LOW_FAR_LEFT, F14_YELLOW_LOW_FAR_LEFT, F14_RED_HIGH_RIGHT, F14_RED_HIGH_RIGHT, F14_RED_HIGH_RIGHT, F14_YELLOW_RIGHT, F14_YELLOW_RIGHT, F14_YELLOW_RIGHT)

    @JvmField
    val F23_HINT00_RECT: Rect = Rect(-250, -500, 1075, 500)

    @JvmField
    val F23_HINT01_RECT: Rect = Rect(1075, -500, 2000, 500)

    @JvmField
    val F23_HINT02_RECT: Rect = Rect(2000, -500, 3300, 500)

    @JvmField
    val F29_DROP_RECT: Rect = Rect(Position(330, -600), Position(650, -480))

    @JvmField
    val F33_RECT: Rect = Rect(-100, -50, 50, 100)

    @JvmField
    val F42_METEOR_RECT: Rect = Rect(-1000, -1500, 4500, 1000)

    @JvmField
    val DOROTHY_METEOR_RECT: Rect = Rect(-2005, -400, 545, 400)

    @JvmField
    val F13_WAVES: List<OzWave> = listOf(
        OzWave(mapOf(BLUE_FLOWER_COW to F13_WAVE_SIZE), null),
        OzWave(
            mapOf(GREEN_FLOWER_COW to F13_WAVE_SIZE),
            "The Green Flower Cows have appeared. Make sure to catch'em all!",
        ),
        OzWave(
            mapOf(WHITE_THORNY_BEAR to F13_WAVE_SIZE),
            "Now the White Thorny Bears. Do the same as you did and hunt them all down.",
        ),
        OzWave(
            mapOf(BROWN_THORNY_BEAR to F13_WAVE_SIZE),
            "It's the Brown Thorny Bears this time. The end is near, so keep it up!",
        ),
        OzWave(
            mapOf(
                BLUE_FLOWER_COW to F13_LAST_BLUE_COWS,
                GREEN_FLOWER_COW to F13_LAST_GREEN_COWS,
                WHITE_THORNY_BEAR to F13_LAST_WHITE_BEARS,
                BROWN_THORNY_BEAR to F13_LAST_BROWN_BEARS,
            ),
            "That's all the monsters! This is really the end, you can do it!",
        ),
    )


}
