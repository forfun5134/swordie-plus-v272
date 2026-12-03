package net.swordie.ms.constants

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.union.UnionRaid
import net.swordie.ms.constants.questlineconstants.LionHeartQuestlineConstants
import net.swordie.ms.enums.FieldOption
import net.swordie.ms.enums.FieldType
import net.swordie.ms.loaders.containerclasses.FieldInfo
import net.swordie.ms.world.field.Field

/**
 * The maps the server treats specially: the boss maps and their waiting, door and reward rooms, the party quest and
 * event maps, and which of them may be teleported into, made to respawn on, or left without a clock.
 *
 * The map data itself (Map.wz) decides the rest; these are the ids the code has to name to run a fight or a party
 * quest at all.
 */
object FieldConstants {

    const val DEMIAN_HARD_FIELD: Int = 350160100
    const val CLOSED_LAB_FIELD: Int = 926120100
    const val MU_LUNG_DOJO_EXIT_FIELD: Int = 925020002
    const val NEGLECTED_ROCKY_MOUNTAIN_FIELD: Int = 931000000
    /** The Map.wz onUserEnter script of every boss waiting room (fieldType 421, and the Ren / Black Mage entry rooms). */
    const val WAITING_ROOM_ENTER_SCRIPT: String = "g_reset"

    @JvmStatic
    fun isBossWaitingRoom(info: FieldInfo): Boolean = info != null && WAITING_ROOM_ENTER_SCRIPT.equals(info.getOnUserEnter())
    /**
     * Whether Spiegelmann's Arcane River skip offer may open on this map. Never on a boss map or its waiting, door or
     * reward rooms (a boss door map sends you back to itself and has a bossIn portal, a waiting room runs g_reset, a
     * reward or timed map has a time limit), nor in event maps or any map with a special field type: GMS only shows
     * the offer in ordinary hunting maps and towns.
     */
    @JvmStatic
    fun allowsSkipOffer(info: FieldInfo, fieldId: Int): Boolean {
        if (info == null || fieldId >= EVENT_FIELD_START || isBossWaitingRoom(info) || info.getTimeLimit() > 0
            || (info.getFieldType() != null && info.getFieldType() != FieldType.DEFAULT) || isEventBlockField(fieldId)) {
            return false
        }
        for (portal in info.getPortals()) {
            val name = portal.getName()
            if (name != null && (name.startsWith("bossIn") || name.startsWith("bossOut"))) {
                return false
            }
        }
        // a boss door map sends the player back to itself
        return info.isTown() || info.getForcedReturn() != fieldId
    }
    /**
     * The map flags that block teleport items and changing channel (TeleportItemLimit, MigrateLimit) are not obeyed
     * on their own. Teleporting out of or into a map is refused only where it would break something: an
     * instance (boss runs, party quests, solo copies), a map that sends you back when you leave or on a timer (boss
     * and event maps: forcedReturn, timeLimit), and the 9xxxxxxxx event, tutorial and story-scene maps.
     */
    @JvmStatic
    fun teleportWouldBreak(chr: Char, field: Field): Boolean {
        if (field.getInfo() == null) {
            return true
        }
        if (chr != null && chr.getInstance() != null && chr.getField() === field) {
            return true
        }
        if (!field.isChannelField()) {
            return true
        }
        val info = field.getInfo()
        if (info.isTown() && !isEventBlockField(field.getId())) {
            return false // a town never traps @go (Fox Point Village blocks teleport items, but @go goes there)
        }
        if (chr != null && JobConstants.isBeginnerJob(chr.getJob().toInt()) && chr.getField() === field &&
            (info.getFieldLimit() and (FieldOption.TeleportItemLimit.getVal() or FieldOption.MigrateLimit.getVal()).toLong()) != 0L
        ) {
            return true // a class's tutorial: leaving it half done can strand its story (first job comes from it)
        }
        return false
    }
    /** The map-data part of {@link #teleportWouldBreak(net.swordie.ms.client.character.Char, net.swordie.ms.world.field.Field)}. */
    @JvmStatic
    fun teleportWouldBreak(info: FieldInfo, fieldId: Int): Boolean {
        // forcedReturn is set on most ordinary maps (the town a player wakes up in), so it can't mean "boss map"
        return info == null || info.getTimeLimit() > 0 || isEventBlockField(fieldId)
    }
    const val UNKNOWN_FIELD_ID: Int = 999999999
    const val HENESYS_FIELD_ID: Int = 100000000
    /** map ids per region: the first digits of a map id name its continent (100 Victoria Island, 450 Arcane River..) */
    const val REGION_SIZE: Int = 1000000
    /** maps from here up are event, tutorial and instance maps (never a real town) */
    const val EVENT_FIELD_START: Int = 900000000

    @JvmStatic
    fun isEventBlockField(fieldId: Int): Boolean = fieldId >= EVENT_FIELD_START

    @JvmStatic
    fun regionOf(fieldId: Int): Int = fieldId / REGION_SIZE
    // Field Id : [Boss Template Id, PosX, PosY, HP]
    @JvmField
    val FIELD_BOSSES: Map<Int, LongArray> = mapOf(
    // Victoria Island
            104_010_200 to longArrayOf(2220000, 127, 35, 80_000), // Forest Trail 2 | Mano
            100_020_101 to longArrayOf(6130101, -550, 215, 1_160_000), // Mushmom Forest Trail | Mushmom
            100_020_301 to longArrayOf(8220007, 195, -685, 2_400_000), // Blue Mushmom Forest | Blue Mushmom
            105_010_301 to longArrayOf(6300005, 1666, 1280, 9_780_000), // Ant Tunnel Square 2 | Zombie Mushmom
            102_020_500 to longArrayOf(9500338, 1670, 2145, 14_540_000), // Gusty Peak | Stumpy
            105_020_400 to longArrayOf(8220009, 1330, 140, 16_830_000), // Cave Exit | Snack Bar
            105_030_500 to longArrayOf(8130100, 375, 130, 22_660_000), // Forbidden Altar | Jr. Balrog
    // Nihal Desert
            260_010_500 to longArrayOf(3220001, 222, 275, 38_740_000), // Dry Desert | Deo
            261_020_300 to longArrayOf(7090000, 400, 167, 42_660_000), // Lab Area C-1 | Security Camera
            261_010_003 to longArrayOf(6090004, 275, 313, 49_040_000), // Lab Unit 103 | Rurumo
            261_020_500 to longArrayOf(8090000, 0, 167, 56_375_000), // Lab Area C-3 | Deet and Roi
            261_030_000 to longArrayOf(8220002, -606, -116, 3_450_000), // Lab - Secret Basement Path | Chimera
    // Ludus Lake
            220_050_200 to longArrayOf(2600613, 252, 1032, 77_760_000), // Lost Time<2> | Timer
            300_010_410 to longArrayOf(5250004, -500, 89, 80_760_000), // Rocky Mountain Cave | Chao
            230_020_100 to longArrayOf(4220000, -100, 580, 80_760_000), // The Seaweed Tower | Seruf
            230_020_101 to longArrayOf(4220000, -178, 580, 80_760_000), // The Hidden Town | Seruf
    // El Nath Mts.
            200_010_302 to longArrayOf(8220000, -91, 83, 80_530_000), // Garden of Darkness II | Eliza
            211_050_000 to longArrayOf(6090001, -473, -397, 95_530_000), // Icy Cold Field | Snow Witch
            211_040_500 to longArrayOf(8220001, -18, 514, 130_530_000), // Sharp Cliff 3 | Snowman
            211_041_400 to longArrayOf(6090000, 1558, 94, 180_530_000), // Forest of Dead Trees IV | Riche
    // Mu Lung Garden
            250_020_300 to longArrayOf(5090001, 1088, -485, 190_530_000), // Practice Field Adv Lv | Master Dummy
            251_010_403 to longArrayOf(9300119, 72, 153, 190_530_000), // Red-Nose Pirate Den 3 | Lord Pirate
            250_010_503 to longArrayOf(7220002, 704, 543, 190_530_000), // Goblin Forest 1 | King Sage Cat
            250_010_304 to longArrayOf(7220000, -432, 393, 195_530_000), // Territory of wandering bear | Tae Roon
            251_010_300 to longArrayOf(5120507, 790, 195, 35_640_000), // Bellflower Valley | Gigantic Bellflower Root
            251_010_102 to longArrayOf(5220004, 650, 61, 18_922_500), // 80-Year-Old Herb Garden | Giant Centipede
            251_010_101 to longArrayOf(6090002, 501, 123, 21_756_000), // 60-Year-Old Herb Garden | Bamboo Warrior
    // Leafre
            240_040_401 to longArrayOf(8220003, -47, 1150, 227_530_000), // Leviathan's Canyon | Leviathan
    // Zipangu: 800040201-203 are Ninja Castle chambers now; its bosses live in the inner halls
    // Temple of Time
            270_010_500 to longArrayOf(2600705, 290, -877, 500_000_000L), // Memory Lane 5 | Dodo
            270_020_500 to longArrayOf(2600710, 70, -529, 700_000_000L), // Road to Regrets 5 | Lilynouch
            270_030_500 to longArrayOf(2600715, -219, -570, 1_200_000_000L), // Road to Oblivion 5 | Lyka
    )
    const val FIELD_BOSS_SPAWN_INTERVAL: Int = 5 * 60 * 1000
    // 5 minutes

    @JvmStatic
    fun isVonbonField(fieldID: Int): Boolean = fieldID > 105200100 && fieldID < 105200120 || fieldID > 105200500 && fieldID < 105200520

    @JvmStatic
    fun isVonBonInstanceField(fieldID: Int): Boolean = fieldID >= 105200100 && fieldID < 105200120 || fieldID >= 105200500 && fieldID < 105200520

    @JvmStatic
    fun isVellumField(fieldID: Int): Boolean {
        return fieldID == 105200800 || fieldID == 105200810 || fieldID == 105200400 || fieldID == 105200410
        // Chaos and Normal
    }

    @JvmStatic
    fun isPierreField(fieldID: Int): Boolean = fieldID == 105200600 || fieldID == BossConstants.PIERRE_CHAOS_FIELDID ||fieldID == 105200200 || fieldID == BossConstants.PIERRE_NORMAL_FIELDID

    @JvmStatic
    fun isNeverInstancedField(fieldId: Int): Boolean {
        return when (fieldId) {
            863000100 -> true // Gollux Out Field
            910000000 -> true // FM
            OzConstants.OZ_LOBBY -> true
            LionHeartQuestlineConstants.TOWER_1_FIELD_ID -> true
            450002010 -> true //Slurpy forest (Exit of Slurpy tree habitat field boss)
            140020200 -> true //Snow-covered Field 3 (Exit of Rien harbor)
            310000000 -> true //Edelstein main map
            310050100 -> true //Verne Mine, power plant Resistance 3rd job adv
            865010200 -> true //Commerci Republic | Berry, out map for instance for quest 17613
            261010600 -> true //Lab- Area B-3 exit from [Magatia's Secret] An Incident, and the Missing Alchemist (3309)
            261000010 -> true //Zenumist Society, Instance warp out from Closed Lab
            450006130 -> true //Morass abandoned area 3 (exit of abandoned area 4)
            else -> false
        }
    }

    @JvmStatic
    fun isAggroField(fieldId: Int): Boolean {
        return when (fieldId) {
            910360001, 910360200 -> false
            else -> true
        }
    }

    @JvmStatic
    fun isUnionRaidField(fieldId: Int): Boolean = fieldId == UnionRaid.GRASS_FIELD || fieldId == UnionRaid.BATTLE_ARENA

    @JvmStatic
    fun isMonsterParkField(id: Int): Boolean = id >= 952020000 && id < 955000000

    @JvmStatic
    fun isPapulatusField(id: Int): Boolean = id == 220080100 || id == 220080200 || id == 220080300

    @JvmStatic
    fun isBossWillField(fieldId: Int): Boolean = BossConstants.getWillMode(fieldId) >= 0

    @JvmStatic
    fun isWillP2Field(fieldId: Int): Boolean = BossConstants.getWillPhase(fieldId) == 2

    @JvmStatic
    fun isWillP1Field(fieldId: Int): Boolean = BossConstants.getWillPhase(fieldId) == 1

    @JvmStatic
    fun isHardWillField(id: Int): Boolean = BossConstants.getWillMode(id) == 2

    @JvmStatic
    fun isVonLeonField(id: Int): Boolean = id == BossConstants.VON_LEON_EASY_FIELDID || id == BossConstants.VON_LEON_NORMAL_FIELDID || id == BossConstants.VON_LEON_HARD_FIELDID

    @JvmStatic
    fun isRanmaruField(id: Int): Boolean = id == BossConstants.RANMARU_NORMAL_MAP || id == BossConstants.RANMARU_HARD_MAP

    @JvmStatic
    fun isCygnusField(id: Int): Boolean = id == BossConstants.CYGNUS_NORMAL_MAP

    @JvmStatic
    fun isVoyageField(id: Int): Boolean {
        return id == 865000100
                || id == 865000200
                || id == 865000300
                || id == 865000400
                || id == 865000501
                || id == 865000900
    }
    /**
     * Field scripts that are never started. halloweenMob: the old Halloween event's monster spawner, set on 22
     * towns; without a script it would only log "could not find script" each time a town loads. mirrorDungeon: the
     * Mirror World dungeon rooms, run by MirrorDungeonInstanceHelper. JinHillah: Verus Hilla's fight and reward maps; the
     * fight is run by VerusHillaInstanceHelper.
     */
    @JvmStatic
    fun isDoNotRunFieldScriptNames(name: String?): Boolean =
        name == null || name.equals("SailField", ignoreCase = true) || name.equals("halloweenMob", ignoreCase = true) ||
                name.equals("mirrorDungeon", ignoreCase = true) || name.equals("JinHillah", ignoreCase = true)

    @JvmStatic
    fun isTowerOfOzField(fieldId: Int): Boolean = fieldId >= 992001000 && fieldId <= 992050000

    @JvmStatic
    fun isTowerOfOzJQField(fieldId: Int): Boolean {
        return fieldId == 992007000 ||     // Undersea Tower of Oz : Undersea 07F (Forest)
                fieldId == 992012000 ||     // Undersea Tower of Oz : Undersea 12F (Jungle)
                fieldId == 992017000 ||     // Undersea Tower of Oz : Undersea 17F (Swamp)
                fieldId == 992019000 ||     // Undersea Tower of Oz : Undersea 19F (Beach)
                fieldId == 992022000 ||     // Undersea Tower of Oz : Undersea 22F (Clouds)
                fieldId == 992023000 ||     // Undersea Tower of Oz : Undersea 23F (Henesys)
                fieldId == 992027000 ||     // Undersea Tower of Oz : Undersea 27F (Forest)
                fieldId == 992041000 ||     // Undersea Tower of Oz : Undersea 41F (Leafre)
                fieldId == 992044000 ||     // Undersea Tower of Oz : Undersea 44F (Burning Leafre)
                fieldId == 992047000 ||     // Undersea Tower of Oz : Undersea 47F (Invisible JQ)
                fieldId == 992048000        // Undersea Tower of Oz : Undersea 48F (Invisible Jungle JQ)
    }

    @JvmStatic
    fun isTowerOfOzRestField(fieldId: Int): Boolean {
        return fieldId == 992005000 ||     // F5
                fieldId == 992015000 ||     // F15
                fieldId == 992025000 ||     // F25
                fieldId == 992035000 ||     // F35
                fieldId == 992045000        // F45
    }

    @JvmStatic
    fun isTowerOfOzBossField(fieldId: Int): Boolean {
        return fieldId == 992010000 ||     // F10
                fieldId == 992020000 ||     // F20
                fieldId == 992030000 ||     // F30
                fieldId == 992040000 ||     // F40
                fieldId == 992050000        // F50
    }
    /**
     * Fields where the mobs do not drop a bunch of equips and use items.
     * @param fieldId
     * @return
     */
    @JvmStatic
    fun isNoItemDropField(fieldId: Int): Boolean {
        if (isTowerOfOzBossField(fieldId)) {
            return false
        }
        return isTowerOfOzField(fieldId) || isVoyageField(fieldId) || isMoonBunnyField(fieldId)
    }

    @JvmStatic
    fun isBypassFieldLimitCheckField(fieldId: Int): Boolean = isTowerOfOzField(fieldId)

    @JvmStatic
    fun isNoClockField(fieldId: Int): Boolean = isTowerOfOzField(fieldId)

    @JvmStatic
    fun isNoFlyField(fieldId: Int): Boolean = isTowerOfOzJQField(fieldId) || fieldId == 992034000

    @JvmStatic
    fun isBossMagnusField(fieldId: Int): Boolean {
        //                  Normal                  Hard                    Easy
        return fieldId == 401060100 || fieldId == 401060200 || fieldId == 401060300
    }

    @JvmStatic
    fun isHardHillaField(fieldId: Int): Boolean = fieldId == 262031300 || fieldId == 262031100

    @JvmStatic
    fun isBossZakumField(fieldId: Int): Boolean = fieldId == BossConstants.EASY_ZAKUM_FIELD || fieldId == BossConstants.NORMAL_ZAKUM_FIELD || fieldId == BossConstants.HARD_ZAKUM_FIELD

    @JvmStatic
    fun isBountyHuntField(fieldId: Int): Boolean = fieldId == 993000000

    @JvmStatic
    fun isNettPyramidField(fieldId: Int): Boolean = fieldId == 926010300

    @JvmStatic
    fun isGuardTheCastleGatesField(fieldId: Int): Boolean = fieldId == 993000100

    @JvmStatic
    fun isCourtshipDancingField(fieldId: Int): Boolean = fieldId == 993000400

    @JvmStatic
    fun isInfernoWolfDenField(fieldId: Int): Boolean = fieldId == 993000500

    @JvmStatic
    fun isGooExplorationField(fieldId: Int): Boolean = fieldId >= 867155900 && fieldId <= 867156400
    /** Dimensional Crack (Ludibrium party quest): its instance starts at stage 1. */
    @JvmStatic
    fun isDimensionalCrackField(fieldId: Int): Boolean = fieldId == 922010100
    /** Lord Pirate (Herb Town party quest): its instance starts at stage 1. */
    @JvmStatic
    fun isLordPirateField(fieldId: Int): Boolean = fieldId == 925100000
    /** Escape (Lion King's Castle party quest): its instance starts at the Hidden Tower. */
    @JvmStatic
    fun isEscapePQField(fieldId: Int): Boolean = fieldId == 921160100
    /** Romeo and Juliet (Magatia party quest): its instance starts in Romeo's or Juliet's Mysterious Lab. */
    @JvmStatic
    fun isRomeoJulietField(fieldId: Int): Boolean = fieldId == 926100000 || fieldId == 926110000
    /** Cooking with Tangyoon (Nautilus party quest): its instance is Tangyoon's Cauldron. */
    @JvmStatic
    fun isTangyoonField(fieldId: Int): Boolean = fieldId == 912080100
    /** Kenta in Danger (Aqua Road party quest): its instance starts at Dangerous Sea 1. */
    @JvmStatic
    fun isKentaPQField(fieldId: Int): Boolean = fieldId == 923040100
    /** Dragon Rider (Leafre party quest): its instance starts at Crimson Sky 1. */
    @JvmStatic
    fun isDragonRiderField(fieldId: Int): Boolean = fieldId == 240080100
    /** Remnant of the Goddess (Orbis party quest): its instance starts at the Center Tower. */
    @JvmStatic
    fun isGoddessPQField(fieldId: Int): Boolean = fieldId == 920010100
    /** Resurrection of the Hoblin King (El Nath party quest): its instance starts at Ice Ravine 1. */
    @JvmStatic
    fun isHoblinKingField(fieldId: Int): Boolean = fieldId == 921120005
    /** Forest of Poison Haze (Cross World party quest): its instance starts at the Pre-Entrance. */
    @JvmStatic
    fun isPoisonHazeField(fieldId: Int): Boolean = fieldId == 930000000
    /** The Ice Knight's Curse: its instance starts at the Frosty Pass Sidepath. */
    @JvmStatic
    fun isIceKnightField(fieldId: Int): Boolean = fieldId == 932000100
    /** Xerxes in Chryse: its instance is the Coliseum (the rest of Chryse no longer exists). */
    @JvmStatic
    fun isChryseField(fieldId: Int): Boolean = fieldId == 200101400
    /** First Time Together (Cross World party quest): its instance starts at Stage 1. */
    @JvmStatic
    fun isFirstTimeTogetherField(fieldId: Int): Boolean = fieldId == 933011000
    /** Ursus (Dimensional Mirror): its instance is the battle map. */
    @JvmStatic
    fun isUrsusField(fieldId: Int): Boolean = fieldId == 970072000
    /** Princess No (Dimensional Mirror): its instance starts at the Temple's 1st floor. */
    @JvmStatic
    fun isPrincessNoField(fieldId: Int): Boolean = fieldId == 811000100 || fieldId == 811002000 || fieldId == 811000500

    @JvmStatic
    fun isNinjaCastleField(fieldId: Int): Boolean = fieldId == 800040200

    @JvmStatic
    fun isMoonBunnyField(fieldId: Int): Boolean = fieldId == 910010000

    @JvmStatic
    fun isNoSpawnMobOnFieldCreate(fieldId: Int): Boolean = isMoonBunnyField(fieldId)

    @JvmStatic
    fun isGloomField(fieldId: Int): Boolean = fieldId == BossConstants.GLOOM_FIELD || fieldId == BossConstants.GLOOM_HARD_FIELD

    @JvmStatic
    fun isAlwaysRespawnInReturnMap(fieldId: Int): Boolean {
        return fieldId == BossConstants.VON_BON_CHAOS_REALM_FIELDID ||
                fieldId == BossConstants.VON_BON_NORMAL_FIELDID
    }
}
