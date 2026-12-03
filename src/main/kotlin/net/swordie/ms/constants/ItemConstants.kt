package net.swordie.ms.constants

import net.swordie.ms.client.character.items.BodyPart
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.client.character.items.EquipPrefix
import net.swordie.ms.client.character.items.FlameRules
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.items.ItemOption
import net.swordie.ms.client.character.items.RequiredJob
import net.swordie.ms.client.character.items.ScrollUpgradeInfo
import net.swordie.ms.client.character.items.SymbolType
import net.swordie.ms.enums.CharPotGrade
import net.swordie.ms.enums.EnchantStat
import net.swordie.ms.enums.EquipBaseStat
import net.swordie.ms.enums.InvType
import net.swordie.ms.enums.ItemGrade
import net.swordie.ms.enums.ItemOptionType
import net.swordie.ms.enums.ScrollStat
import net.swordie.ms.enums.SpecStat
import net.swordie.ms.enums.SpellTraceScrollType
import net.swordie.ms.enums.WeaponType
import net.swordie.ms.life.drop.Drop
import net.swordie.ms.life.drop.DropInfo
import net.swordie.ms.life.pet.PetSkill
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.loaders.StringData
import net.swordie.ms.util.Util
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.util.TreeMap
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Supplier
import java.util.regex.Pattern

object ItemConstants {

    // filled from cube uses on any channel thread
    private val weightedItemOptionsCache: MutableMap<WeightedItemOptionKey, MutableList<Int>> = ConcurrentHashMap()

    // Important Item IDs
    const val BROKEN_BOX_PIECE: Int = 2432468
    const val HIDDEN_RING_BOX: Int = 2028273
    const val OZ_POINT_POUCH: Int = 2432464
    const val NODESTONE: Int = 2435719
    const val SPELL_TRACE_ID: Int = 4001832
    const val HYPER_TELEPORT_ROCK: Int = 5040004
    const val INTENSE_POWER_CRYSTAL: Int = 4001886
    const val RED_CUBE: Int = 5062009
    const val BLACK_CUBE: Int = 5062010
    const val OCCULT_CUBE: Int = 2711000
    const val MEISTER_CUBE: Int = 2711004
    const val CRAFTSMAN_CUBE: Int = 2711003
    const val BONUS_POT_CUBE: Int = 5062500
    const val SPECIAL_BONUS_POT_CUBE: Int = 5062501
    const val WHITE_BONUS_POT_CUBE: Int = 5062503
    // Heroic cash cubes: Glowing / Bright work like Red / Black, the bonus ones like the Bonus Potential Cube
    const val GLOWING_CUBE: Int = 5062028
    const val BRIGHT_CUBE: Int = 5062029
    const val BONUS_GLOWING_CUBE: Int = 5062505
    const val BONUS_BRIGHT_CUBE: Int = 5062506
    const val NEBULITE_SOCKET_CREATOR: Int = 2930000
    const val NEBULITE_DIFFUSER: Int = 5750001
    const val NEBULITE_BOX: Int = 2430692

    // Items with their own use handler (ItemHandler)
    const val RETURN_SCROLL_NEAREST_TOWN: Int = 2030000
    const val FAMILIAR_ESSENCE: Int = 2000039
    const val BEAST_TAMER_SP_RESET_SCROLL: Int = 2500004
    const val ITEM_TAG: Int = 5060000
    const val ITEM_TAG_CLEAR: Int = 5060010
    const val SP_RESET_1ST_JOB: Int = 5050001
    const val SP_RESET_2ND_JOB: Int = 5050002
    const val SP_RESET_3RD_JOB: Int = 5050003
    const val SP_RESET_4TH_JOB: Int = 5050004 // the last digit is the job advancement
    const val SP_RESET_SCROLL: Int = 5051001
    const val BEAST_TAMER_ANIMAL_SP_RESET: Int = 5050015
    const val VIOLET_CUBE: Int = 5062024
    const val SUPER_MEGAPHONE: Int = 5072000
    const val ITEM_MEGAPHONE: Int = 5076000
    const val TRIPLE_MEGAPHONE: Int = 5077000
    const val FUSION_ANVIL: Int = 5062400
    const val FUSION_ANVIL_2: Int = 5062405
    const val PLATINUM_SCISSORS_OF_KARMA: Int = 5520001
    const val FAMILIAR_SLOT_COUPON: Int = 5060081
    const val FAMILIAR_SLOT_COUPON_2: Int = 5742004
    const val RED_FAMILIAR_CARD: Int = 5060075
    const val RED_FAMILIAR_CARD_2: Int = 5743005
    const val MYSTICAL_FAMILIAR_CARD: Int = 2855000
    const val MYSTICAL_FAMILIAR_CARD_2: Int = 2855001
    const val FAMILIAR_BREAKTHROUGH_CARD: Int = 5060076
    const val FAMILIAR_BREAKTHROUGH_CARD_2: Int = 5742001
    const val CARTA_INDIGO_PEARL: Int = 5155000
    const val CARTA_TEAL_PEARL: Int = 5155004
    const val CARTA_SCARLET_PEARL: Int = 5155005
    const val ANGELIC_BUSTER_DEFAULT_WING: Int = 5010093
    const val CONTINENTAL_RETURN_SCROLL: Int = 2430238
    const val BUFF_FREEZER: Int = 5133000
    const val BUFF_FREEZER_2: Int = 5133001
    const val BUFF_FREEZER_ETC: Int = 4143000
    const val CHEAP_MEGAPHONE: Int = 5070000
    const val MEGAPHONE: Int = 5071000
    const val HEART_MEGAPHONE: Int = 5073000
    const val SKULL_MEGAPHONE: Int = 5074000
    const val CAKE_MEGAPHONE: Int = 5079001
    const val PIE_MEGAPHONE: Int = 5079002
    const val ECHO_MEGAPHONE: Int = 5079004
    const val MEGAPHONE_MIN_LEVEL: Int = 10
    const val SCISSORS_OF_KARMA: Int = 5520000
    const val OSWELLS_SCISSORS_OF_KARMA: Int = 5520006
    const val SHARING_TAG: Int = 5521000
    const val PET_NAME_TAG: Int = 5170000
    const val ANDROID_NAMING_COUPON: Int = 5700000
    const val RESPAWN_TOKEN: Int = 5510000
    const val HOUSE_WEDDING_TICKET: Int = 5250500
    const val PET_SNACK: Int = 5460000
    const val MAGICAL_HOURGLASS_FIRST: Int = 5500000
    const val MAGICAL_HOURGLASS_LAST: Int = 5500009
    const val BEAUTY_FACE_SLOT_COUPON: Int = 5552000
    const val BEAUTY_HAIR_SLOT_COUPON: Int = 5553000
    const val BEAUTY_SKIN_SLOT_COUPON: Int = 5554000
    // map area items (Item/Cash/0528.img)
    const val PASSED_GAS: Int = 5281000
    const val FLORAL_SCENT: Int = 5281001
    const val STINKBOMB: Int = 5281003
    const val FLORAL_SCENT_2: Int = 5281004
    const val ITEM_GUARD: Int = 5060001
    const val ITEM_GUARD_7: Int = 5061000
    const val ITEM_GUARD_30: Int = 5061001
    const val ITEM_GUARD_90: Int = 5061002
    const val ITEM_GUARD_365: Int = 5061003
    // pet skill items: 5190xxx add a skill, 5191xxx remove one
    const val PET_SKILL_REMOVE_FIRST: Int = 5191000
    // Basic ammunition (starter kits, !projectiles)
    const val SUBI_THROWING_STARS: Int = 2070000
    const val ARROW_FOR_BOW: Int = 2060000
    const val ARROW_FOR_CROSSBOW: Int = 2061000
    const val BULLET: Int = 2330000
    const val MIRACULOUS_CHAOS_SCROLL_50: Int = 2049133 // Tradeable
    const val MIRACULOUS_CHAOS_SCROLL_60: Int = 2049116 // Account-bound
    const val CHAOS_SCROLL_OF_GOODNESS_50: Int = 2049129 // Tradeable
    const val INCREDIBLE_CHAOS_SCROLL_OF_GOODNESS_20: Int = 2049136 // Tradeable
    const val INCREDIBLE_CHAOS_SCROLL_OF_GOODNESS_40: Int = 2049137 // Untradeable
    const val INCREDIBLE_CHAOS_SCROLL_OF_GOODNESS_50: Int = 2049165 // Untradeable
    const val INCREDIBLE_CHAOS_SCROLL_OF_GOODNESS_60: Int = 2049153 // Untradeable
    const val INNOCENCE_SCROLL_20: Int = 2049607 // Untradeable
    const val INNOCENCE_SCROLL_40: Int = 2049605 // Tradeable
    const val INNOCENCE_SCROLL_50: Int = 2049606 // Tradeable
    const val INNOCENCE_SCROLL_60: Int = 2049611 // Untradeable
    const val INNOCENCE_SCROLL_100: Int = 2049610 // Untradeable

    // Rebirth Flames
    const val REBIRTH_FLAME_110: Int = 2048700 // Tradeable
    const val REBIRTH_FLAME_120: Int = 2048701 // Tradeable
    const val REBIRTH_FLAME_130: Int = 2048702 // Tradeable
    const val REBIRTH_FLAME_140: Int = 2048703 // Tradeable
    const val REBIRTH_FLAME_150: Int = 2048704 // Tradeable
    const val POWERFUL_REBIRTH_FLAME: Int = 2048716 // Tradeable
    const val ETERNAL_REBIRTH_FLAME: Int = 2048717 // Tradeable
    const val PET_EQUIP_ATT_20: Int = 2048043
    const val PET_EQUIP_MATT_20: Int = 2048044

    // Swordie Items
    const val SWORDIE_COIN: Int = 4310096
    const val GOLDEN_MAPLE_LEAF: Int = 4000313
    const val MAPLE_LEAF_GOLD: Int = 4430000

    // Boss-dropped Items
    const val CRUSADER_COIN: Int = 4310018
    const val BOSS_MEDAL_OF_HONOR: Int = 2433103 // gives Honor EXP for Inner Ability
    const val BLACK_MAGE_TOKEN: Int = 2432009
    const val COMMERCI_DENARO: Int = 4310100
    const val POWER_ELIXIR: Int = 2022176 // Tradeable
    const val REINDEER_MILK: Int = 2020013 // Tradeable
    const val ELIXIR: Int = 2000004 // Tradeable
    const val ALL_CURE_POTION: Int = 2001556
    const val EXP_COUPON_2X_1_HOUR: Int = 2450042
    const val ARCANE_SYMBOL_VANISHING_JOURNEY: Int = 1712001
    const val SUNSET_DEW: Int = 2020015 // Tradeable
    const val SUNRISE_DEW: Int = 2020014 // Tradeable

    // Ari FM NPC Sold items
    const val RANDOM_DAMAGE_SKIN_BOX: Int = 2632129
    const val RANDOM_CHAIR_BOX: Int = 2022936 // [PMD] Chair Box

    // Kaiser Color Change Item
    const val FINAL_FORM_MAIN_COLOR_CHANGE_COUPON: Int = 2350004
    const val FINAL_FORM_SUB_COLOR_CHANGE_COUPON: Int = 2350005
    const val FINAL_FORM_PREMIUM_BLACK_COUPON: Int = 2350006
    const val FINAL_FORM_RESET_COUPON: Int = 2350007
    const val CUSTOM_TITLE_ITEM_ID: Int = 3700623
    const val CUSTOM_BOOST_TITLE_ITEM_ID: Int = 3700870
    private const val TITLE_PREFIX: Int = 370
    const val EMPTY_SOCKET_ID: Int = 3
    const val INACTIVE_SOCKET: Short = 0
    const val MIN_LEVEL_FOR_SOUL_SOCKET: Short = 75
    const val SOUL_ENCHANTER_BASE_ID: Int = 2590000
    const val SOUL_ITEM_BASE_ID: Int = 2591000
    const val MAX_SOUL_CAPACITY: Int = 1000
    const val SOUL_MP_ITEM_ID: Int = 4001536
    const val MOB_DEATH_SOUL_MP_COUNT: Int = 7 // SoulMP per Orb
    const val SOUL_ORBS_PER_DEATH: Int = 1 // # Orbs created per Mob death
    const val MOB_CARD_BASE_ID: Int = 2380000
    const val FAMILIAR_PREFIX: Int = 996
    const val MAX_ARCANE_SYMBOL_LEVEL: Int = 20
    const val MAX_AUTH_SYMBOL_LEVEL: Int = 11
    const val MAX_SKIN: Byte = 13
    private val log: Logger = LogManager.getRootLogger()

    /** GMS since v267 (Potential Stamps removed): new and rerolled potential always has 3 lines. */
    const val THIRD_LINE_CHANCE: Int = 100
    const val NEBILITE_BASE_ID: Int = 3060000
    const val NEB_D_PROP: Int = 40
    const val NEB_C_PROP: Int = 20
    const val NEB_B_PROP: Int = 15
    const val NEB_A_PROP: Int = 15
    const val NEB_S_PROP: Int = 10

    // Cash shop
    const val SURPRISE_STYLE_BOX: Int = 5222060
    @JvmField
    val DECENT_SKILL_ITEM_OPTION: IntArray = intArrayOf(
        31001, // Haste
        31002, // Mystic Door
        31003, // Sharp Eyes
        31004, // Hyper Body
        41005, // Combat Orders
        41006, // Advanced Blessing
        41007, // Speed Infusion
    )
    @JvmField
    val DECENT_SKILL_SOCKET_OPTION: IntArray = intArrayOf(
        3370, // Haste
        3380, // Mystic Door
        3390, // Sharp Eyes
        3400, // Hyper Body
        4470, // Combat Orders
        4480, // Advanced Blessing
        4490, // Speed Infusion
    )
    @JvmField
    val HORNTAIL_NECKLACE: IntArray = intArrayOf(
        1122000, // Horntail Necklace
        1122076, // Chaos Horntail Necklace
        1122151, // Chaos Horntail Necklace (+2)
        1122249, // Dream Horntail Necklace
        1122278, // Mystic Horntail Necklace
    )
    const val MAX_HAMMER_SLOTS: Short = 2
    private val soulPotList: Array<Int> = arrayOf(
        // flat
        32001, // STR
        32002, // DEX
        32003, // INT
        32004, // LUK
        32005, // MHP
        32006, // MMP
        32009, // Speed
        32010, // Jump
        32011, // ATT
        32012, // MATT
        // rate
        32041, // STR
        32042, // DEX
        32043, // INT
        32044, // LUK
        32045, // MHP
        32046, // MMP
        32051, // ATT
        32053, // MATT
        32057, // CR
        32070, // DAM
        32086, // AS
        32087, // AS
        32291, // IED
        32601, // BD
    )
    private const val CHAOS_RING: Int = 1114305
    private const val CHAOS_RING_ALT: Int = 1114306

    /** Rings without upgrade slots that still take potential. */
    private val TUC_IGNORE_ITEMS: MutableSet<Int> = mutableSetOf(

                    1113231, // Master Ring SS
                    1114301, // Heroic Vengeful Ring
                    1114302, // Synergy Ring
                    1114304, // Heroic Cosmos Ring
                    CHAOS_RING, // accepted by event potential scrolls and cubes
                    CHAOS_RING_ALT,
                    1114308, // Heroic Tenebris Expedition Ring (Stage 1)
                    1114309, // Heroic Tenebris Expedition Ring (Stage 2)
                    1114310, // Heroic Tenebris Expedition Ring (Stage 3)
                    1114311, // Heroic Tenebris Expedition Ring (Complete)
                    1114323 // Heroic Cosmos Ring

    )
    @JvmField
    val NON_KMS_BOSS_SETS: IntArray = intArrayOf(
        127, // Amaterasu
        128, // Oyamatsumi
        129, // Ame-no-Uzume
        130, // Tsukuyomi
        131, // Susano-o
        315, // Cracked Gollux
        316, // Solid Gollux
        317, // Reinforced Gollux
        318, // Superior Gollux
        328, // Sweetwater
    )
    @JvmField
    val NON_KMS_BOSS_ITEMS: IntArray = intArrayOf(
        1032224, // Sweetwater Earrings
        1022211, // Sweetwater Monocle
        1012438, // Sweetwater Tattoo
        1152160, // Sweetwater Shoulder
        1132247, // Sweetwater Belt
        1122269, // Sweetwater Pendant
    )

    // Spell tracing
    private const val BASE_ST_COST: Int = 30
    private const val INNOCENCE_ST_COST: Int = 1337
    /** The window ignores an Innocence entry whose option is 0 or 2; 1 asks to confirm a reset that also clears Star Force. */
    private const val INNOCENCE_OPTION_RESET_STARS: Int = 1
    private const val CLEAN_SLATE_ST_COST: Int = 200

    // Flames
    @JvmField
    val WEAPON_FLAME_MULTIPLIER: DoubleArray = doubleArrayOf(
        1.0, 2.2, 3.65, 5.35, 7.3, 8.8, 10.25
    )
    @JvmField
    val WEAPON_FLAME_MULTIPLIER_BOSS_WEAPON: DoubleArray = doubleArrayOf(
        1.0, 1.0, 3.0, 4.4, 6.05, 8.0, 10.25
    ) // Boss weapons do not ever roll stat level 1/2.
    const val EQUIP_FLAME_LEVEL_DIVIDER: Short = 40
    const val EQUIP_FLAME_LEVEL_DIVIDER_EXTENDED: Short = 20

    // Self-made drops per mob
    @JvmField
    val consumableDropsPerLevel: MutableMap<Int, MutableSet<DropInfo>> = HashMap()
    const val SWORD: Int = 1302000
    const val MASSIVE_SHADOW: Int = 1562000
    const val SHARP_SHADOW: Int = 1572000
    const val WHITE_POTION: Int = 2000002
    const val BASIC_DAMAGE_SKIN: Int = 2433271
    const val SUSPICIOUS_FAUXMILIAR_FAMILIAR: Int = 2871251
    init {
        initConsumableDrops()
    }
    @JvmStatic
    fun initConsumableDrops() {
        consumableDropsPerLevel.put(0, mutableSetOf(
                DropInfo(2000000, 500), /*Red Potion*/
                DropInfo(2000003, 500) /*Blue Potion*/
        ))
        consumableDropsPerLevel.put(20, mutableSetOf(
                DropInfo(2000002, 500), /*White Potion*/
                DropInfo(2000006, 500) /*Mana Elixir*/
        ))
        consumableDropsPerLevel.put(40, mutableSetOf(
                DropInfo(2001527, 500), /*Unagi*/
                DropInfo(2022000, 500) /*Pure Water*/
        ))
        consumableDropsPerLevel.put(60, mutableSetOf(
                DropInfo(2001527, 500), /*Unagi*/
                DropInfo(2022000, 500) /*Pure Water*/
        ))
        consumableDropsPerLevel.put(80, mutableSetOf(
                DropInfo(2001001, 500), /*Ice Cream Pop*/
                DropInfo(2001002, 500) /*Pure Water*/
        ))
        consumableDropsPerLevel.put(100, mutableSetOf(
                DropInfo(2020012, 500), /*Melting Cheese*/
                DropInfo(2020013, 500), /*Reindeer Milk*/
                DropInfo(2020014, 500), /*Sunrise Dew*/
                DropInfo(2020015, 500), /*Sunset Dew*/
                DropInfo(2050004, 100) /*All Cure*/
        ))
    }
    @JvmStatic
    fun getGenderFromId(nItemID: Int): Int {
        var result: Int = 0

        if (nItemID / 1000000 != 1 && getItemPrefix(nItemID) != 254 || getItemPrefix(nItemID) == 119 || getItemPrefix(nItemID) == 168
                || getItemPrefix(nItemID) == EquipPrefix.PetWear.getVal())
            return 2
        when (nItemID / 1000 % 10) {
            0 -> result = 0
            1 -> result = 1
            else -> return 2
        }
        return result
    }
    @JvmStatic
    fun getBodyPartFromItem(nItemID: Int, gender: Int): Int {
        val arr = getBodyPartArrayFromItem(nItemID, gender)
        return if (arr.size > 0) arr.get(0) else 0
    }
    @JvmStatic
    fun getBodyPartArrayFromItem(itemID: Int, genderArg: Int): MutableList<Int> {
        val gender = getGenderFromId(itemID)
        val prefix = EquipPrefix.getByVal(getItemPrefix(itemID))
        val bodyPartList: MutableList<Int> = ArrayList()
        if (prefix == null || (prefix != EquipPrefix.Emblem && prefix != EquipPrefix.Bit &&
                gender != 2 && genderArg != 2 && gender != genderArg)) {
            return bodyPartList
        }
        when (prefix) {
            EquipPrefix.Hat -> {
                bodyPartList.add(BodyPart.Hat.getVal())
                bodyPartList.add(BodyPart.CPBHat.getVal())
                bodyPartList.add(BodyPart.EvanHat.getVal())
                bodyPartList.add(BodyPart.APHat.getVal())
                bodyPartList.add(BodyPart.DUHat.getVal())
                bodyPartList.add(BodyPart.ZeroHat.getVal())
            }
            EquipPrefix.FaceAccessory -> {
                bodyPartList.add(BodyPart.FaceAccessory.getVal())
                bodyPartList.add(BodyPart.CPBFaceAccessory.getVal())
                bodyPartList.add(BodyPart.APFaceAccessory.getVal())
                bodyPartList.add(BodyPart.DUFaceAccessory.getVal())
                bodyPartList.add(BodyPart.ZeroFaceAccessory.getVal())
            }
            EquipPrefix.EyeAccessory -> {
                bodyPartList.add(BodyPart.EyeAccessory.getVal())
                bodyPartList.add(BodyPart.CPBEyeAccessory.getVal())
                bodyPartList.add(BodyPart.APEyeAccessory.getVal())
                bodyPartList.add(BodyPart.DUEyeAccessory.getVal())
                bodyPartList.add(BodyPart.ZeroEyeAccessory.getVal())
            }
            EquipPrefix.Earrings -> {
                bodyPartList.add(BodyPart.Earrings.getVal())
                bodyPartList.add(BodyPart.CPBEarrings.getVal())
                bodyPartList.add(BodyPart.APEarrings.getVal())
                bodyPartList.add(BodyPart.DUEarrings.getVal())
                bodyPartList.add(BodyPart.ZeroEarrings.getVal())
            }
            EquipPrefix.Top, EquipPrefix.Overall -> {
                bodyPartList.add(BodyPart.Top.getVal())
                bodyPartList.add(BodyPart.CPBTop.getVal())
                bodyPartList.add(BodyPart.APTop.getVal())
                bodyPartList.add(BodyPart.DUTop.getVal())
                bodyPartList.add(BodyPart.ZeroTop.getVal())
            }
            EquipPrefix.Bottom -> {
                bodyPartList.add(BodyPart.Bottom.getVal())
                bodyPartList.add(BodyPart.CPBBottom.getVal())
                bodyPartList.add(BodyPart.APBottom.getVal())
                bodyPartList.add(BodyPart.DUBottom.getVal())
                bodyPartList.add(BodyPart.ZeroBottom.getVal())
            }
            EquipPrefix.Shoes -> {
                bodyPartList.add(BodyPart.Shoes.getVal())
                bodyPartList.add(BodyPart.CPBShoes.getVal())
                bodyPartList.add(BodyPart.APShoes.getVal())
                bodyPartList.add(BodyPart.DUShoes.getVal())
                bodyPartList.add(BodyPart.ZeroShoes.getVal())
            }
            EquipPrefix.Gloves -> {
                bodyPartList.add(BodyPart.Gloves.getVal())
                bodyPartList.add(BodyPart.CPBGloves.getVal())
                bodyPartList.add(BodyPart.APGloves.getVal())
                bodyPartList.add(BodyPart.DUGloves.getVal())
                bodyPartList.add(BodyPart.ZeroGloves.getVal())
            }
            EquipPrefix.Shield, EquipPrefix.Katara, EquipPrefix.SecondaryWeapon, EquipPrefix.AstraSecondary, EquipPrefix.Lapis -> {
                if (isZeroSecondary(itemID)) {
                bodyPartList.add(BodyPart.ZeroSecondary.getVal())
                } else {
                bodyPartList.add(BodyPart.Shield.getVal())
                bodyPartList.add(BodyPart.CPBShield.getVal())
            }
            }
            EquipPrefix.Lazuli -> {
                bodyPartList.add(BodyPart.Weapon.getVal())
                bodyPartList.add(BodyPart.CPBWeapon.getVal())
            }
            EquipPrefix.Cape -> {
                bodyPartList.add(BodyPart.Cape.getVal())
                bodyPartList.add(BodyPart.CPBCape.getVal())
                bodyPartList.add(BodyPart.APCape.getVal())
                bodyPartList.add(BodyPart.DUCape.getVal())
                bodyPartList.add(BodyPart.ZeroCape.getVal())
            }
            EquipPrefix.Ring -> {
                bodyPartList.add(BodyPart.Ring1.getVal())
                bodyPartList.add(BodyPart.CPBRing1.getVal())
                bodyPartList.add(BodyPart.Ring2.getVal())
                bodyPartList.add(BodyPart.CPBRing2.getVal())
                bodyPartList.add(BodyPart.Ring3.getVal())
                bodyPartList.add(BodyPart.CPBRing3.getVal())
                bodyPartList.add(BodyPart.Ring4.getVal())
                bodyPartList.add(BodyPart.CPBRing4.getVal())
                if (ItemData.isSkillRing(itemID)) {
                    bodyPartList.add(BodyPart.SpecialRing.getVal())
                }
                bodyPartList.add(BodyPart.APRing1.getVal())
                bodyPartList.add(BodyPart.APRing2.getVal())
                bodyPartList.add(BodyPart.APRing3.getVal())
                bodyPartList.add(BodyPart.APRing4.getVal())
                bodyPartList.add(BodyPart.ZeroRing1.getVal())
                bodyPartList.add(BodyPart.ZeroRing2.getVal())
            }
            EquipPrefix.Pendant -> {
                bodyPartList.add(BodyPart.Pendant.getVal())
                bodyPartList.add(BodyPart.CPBPendant.getVal())
                bodyPartList.add(BodyPart.ExtendedPendant.getVal())
                bodyPartList.add(BodyPart.ZeroPendant.getVal())
                bodyPartList.add(BodyPart.ZeroExtendedPendant.getVal())
            }
            EquipPrefix.Belt -> {
                bodyPartList.add(BodyPart.Belt.getVal())
                bodyPartList.add(BodyPart.CPBBelt.getVal())
            }
            EquipPrefix.Medal -> bodyPartList.add(BodyPart.Medal.getVal())
            EquipPrefix.Shoulder -> {
                bodyPartList.add(BodyPart.Shoulder.getVal())
                bodyPartList.add(BodyPart.CPBShoulder.getVal())
            }
            EquipPrefix.PocketItem -> bodyPartList.add(BodyPart.PocketItem.getVal())
            EquipPrefix.MonsterBook -> bodyPartList.add(BodyPart.MonsterBook.getVal())
            EquipPrefix.Badge -> bodyPartList.add(BodyPart.Badge.getVal())
            EquipPrefix.Emblem -> bodyPartList.add(BodyPart.Emblem.getVal())
            EquipPrefix.Totem -> {
                bodyPartList.add(BodyPart.Totem1.getVal())
                bodyPartList.add(BodyPart.Totem2.getVal())
                bodyPartList.add(BodyPart.Totem3.getVal())
            }
            EquipPrefix.MachineEngine -> bodyPartList.add(BodyPart.MachineEngine.getVal())
            EquipPrefix.MachineArm -> bodyPartList.add(BodyPart.MachineArm.getVal())
            EquipPrefix.MachineLeg -> bodyPartList.add(BodyPart.MachineLeg.getVal())
            EquipPrefix.MachineFrame -> bodyPartList.add(BodyPart.MachineFrame.getVal())
            EquipPrefix.MachineTransistor -> bodyPartList.add(BodyPart.MachineTransistor.getVal())
            EquipPrefix.Android -> bodyPartList.add(BodyPart.Android.getVal())
            EquipPrefix.MechanicalHeart -> bodyPartList.add(BodyPart.MechanicalHeart.getVal())
            EquipPrefix.Bit -> {
                for (id in BodyPart.BitsBase.getVal()..BodyPart.BitsEnd.getVal()) {
                    bodyPartList.add(id)
                }
            }
            EquipPrefix.ArcaneSymbol -> {
                if (isGrandSymbol(itemID)) {
                    for (id in BodyPart.GSSBase.getVal() until BodyPart.GSSEnd.getVal()) {
                        bodyPartList.add(id)
                    }
                }
                for (id in 1600..1605) {
                    bodyPartList.add(id)
                }
                for (id in 1700..1705) {
                    bodyPartList.add(id)
                }
            }
            EquipPrefix.PetWear -> {
                bodyPartList.add(BodyPart.PetWear1.getVal())
                bodyPartList.add(BodyPart.PetWear2.getVal())
                bodyPartList.add(BodyPart.PetWear3.getVal())
                bodyPartList.add(BodyPart.CPetWear1.getVal())
                bodyPartList.add(BodyPart.CPetWear2.getVal())
                bodyPartList.add(BodyPart.CPetWear3.getVal())
            }
            EquipPrefix.TamingMob -> bodyPartList.add(BodyPart.TamingMob.getVal())
            EquipPrefix.Saddle -> bodyPartList.add(BodyPart.Saddle.getVal())
            EquipPrefix.EvanHat -> bodyPartList.add(BodyPart.EvanHat.getVal())
            EquipPrefix.EvanPendant -> bodyPartList.add(BodyPart.EvanPendant.getVal())
            EquipPrefix.EvanWing -> bodyPartList.add(BodyPart.EvanWing.getVal())
            EquipPrefix.EvanShoes -> bodyPartList.add(BodyPart.EvanShoes.getVal())
            else -> {
                if (isLongOrBigSword(itemID) || isWeapon(itemID)) {
                    bodyPartList.add(BodyPart.Weapon.getVal())
                    bodyPartList.add(BodyPart.CPBWeapon.getVal())
                    bodyPartList.add(BodyPart.APWeapon.getVal())
                    if (isFan(itemID)) {
                        bodyPartList.add(BodyPart.HakuFan.getVal())
                    } else {
                        bodyPartList.add(BodyPart.ZeroWeapon.getVal())
                    }
                } else {
                    log.debug("Unknown type? id = " + itemID)
                }
            }
        }
        return bodyPartList
    }
    @JvmStatic
    fun isNotSetItemApplyBodyPart(bodyPartVal: Int): Boolean {
        return bodyPartVal == BodyPart.HakuFan.getVal()
    }
    @JvmStatic
    fun getItemPrefix(nItemID: Int): Int {
        return nItemID / 10000
    }
    @JvmStatic
    fun getItemIdFromAnvilIdAndOriginId(itemId: Int, anvilId: Int): Int {
        return (getItemPrefix(itemId) * 10000) + anvilId
    }
    @JvmStatic
    fun isLongOrBigSword(nItemID: Int): Boolean {
        return isLapis(nItemID) || isLazuli(nItemID)
    }
    @JvmStatic
    fun isLapis(nItemID: Int): Boolean {
        return getItemPrefix(nItemID) == EquipPrefix.Lapis.getVal()
    }
    @JvmStatic
    fun isLazuli(nItemID: Int): Boolean {
        return getItemPrefix(nItemID) == EquipPrefix.Lazuli.getVal()
    }
    @JvmStatic
    fun isFan(nItemID: Int): Boolean {
        return getItemPrefix(nItemID) == EquipPrefix.Fan.getVal()
    }
    @JvmStatic
    fun getWeaponType(itemID: Int): WeaponType? {
        if (itemID / 1000000 != 1) {
            return null
        }
        // newer weapons share a prefix with an older type (1213xxx Bladecaster, 1403xxx Martial Brace...)
        val subType = WeaponType.getByVal((itemID / 1000) % 1000)
        if (subType != null && subType.getVal() >= 100) {
            return subType
        }
        return WeaponType.getByVal(getItemPrefix(itemID) % 100)
    }
    @JvmStatic
    fun isThrowingItem(itemID: Int): Boolean {
        return isThrowingStar(itemID) || isBullet(itemID) || isBowArrow(itemID)
    }
    @JvmStatic
    fun isThrowingStar(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 207
    }
    @JvmStatic
    fun isBullet(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 233
    }
    @JvmStatic
    fun isBowArrow(itemID: Int): Boolean {
        return itemID / 1000 == 2060
    }
    @JvmStatic
    fun isFamiliar(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 287 || getItemPrefix(itemID) == 288
    }
    @JvmStatic
    fun isEnhancementScroll(scrollID: Int): Boolean {
        return scrollID / 100 == 20493
    }
    @JvmStatic
    fun isPotentialScroll(itemId: Int): Boolean {
        return itemId / 100 == 20494 || itemId / 100 == 20497
    }
    @JvmStatic
    fun isBonusPotentialScroll(itemId: Int): Boolean {
        return itemId >= 2048305 && itemId <= 2048338
    }
    @JvmStatic
    fun isFusionAnvil(itemId: Int): Boolean {
        return itemId / 100 == 20499
    }
    @JvmStatic
    fun isHat(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Hat.getVal()
    }
    @JvmStatic
    fun isWeapon(itemID: Int): Boolean {
        return itemID >= 1210000 && itemID < 1600000 || itemID / 10000 == 170
    }

    // v271 client weapon types (table at 0x148865db4); a weapon outside it gets no Character.wz path
    private val CLIENT_WEAPON_TYPES: MutableSet<Int> = mutableSetOf(
        21, 22, 23, 24, 25, 26, 27, 28, 29, 30, 31, 32,
                    33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 52, 53, 54, 56, 57, 58, 59, 213, 214,
                    215, 216, 253, 254, 403, 404, 433
    )
    // groups whose ids with a thousands digit above 2 are their own type (1213xxx = 213)
    private val CLIENT_FOUR_DIGIT_WEAPON_GROUPS: MutableSet<Int> = mutableSetOf(
        21, 22, 23, 25, 26, 27, 28, 29, 30,
                    31, 32, 33, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 52, 53, 54, 56, 57, 58, 59
    )

    /**
    * False for a weapon the v271 client can't build an item for (fans, 155xxxx): a shop row with one
    * disconnects the client once it scrolls into view.
     */
    @JvmStatic
    fun isWeaponKnownToClient(itemID: Int): Boolean {
        if (itemID < 1210000 || itemID >= 1600000 || itemID / 10000 == 150 || itemID / 10000 == 151) {
            return true
        }
        val group = (itemID / 10000) % 100
        var type = group
        if ((itemID / 1000) % 10 > 2 && CLIENT_FOUR_DIGIT_WEAPON_GROUPS.contains(group)) {
            type = group * 10 + (itemID / 1000) % 10
        }
        return CLIENT_WEAPON_TYPES.contains(type)
    }

    // old two-handed fan -> its Spirit Walker Fan (same name or tier); Kanna moved to 1254xxx in the Sengoku revamp
    private val OLD_FAN_PAIRS: IntArray = intArrayOf(
        1552000, 1254001, 1552001, 1254002, 1552002, 1254003, 1552003, 1254004, 1552004, 1254005, 1552005,
        1254006, 1552006, 1254007, 1552007, 1254046, 1552008, 1254009, 1552009, 1254010, 1552010, 1254012,
        1552011, 1254014, 1552012, 1254061, 1552013, 1254062, 1552014, 1254065, 1552015, 1254021, 1552016,
        1254067, 1552017, 1254003, 1552018, 1254007, 1552019, 1254008, 1552020, 1254009, 1552021, 1254003,
        1552022, 1254005, 1552023, 1254031, 1552024, 1254007, 1552025, 1254008, 1552026, 1254003, 1552027,
        1254006, 1552028, 1254009, 1552033, 1254063, 1552034, 1254064, 1552035, 1254066, 1552036, 1254003,
        1552037, 1254006, 1552038, 1254009, 1552039, 1254068, 1552040, 1254016, 1552044, 1254015, 1552045,
        1254043, 1552046, 1254012, 1552047, 1254060, 1552048, 1254001, 1552049, 1254001, 1552050, 1254002,
        1552051, 1254003, 1552052, 1254004, 1552053, 1254005, 1552054, 1254006, 1552055, 1254007, 1552056,
        1254012, 1552057, 1254061, 1552058, 1254046, 1552059, 1254047, 1552060, 1254069, 1552061, 1254048,
        1552063, 1254023, 1552064, 1254008, 1552065, 1254049, 1552068, 1254042, 1552069, 1254052, 1552070,
        1254053, 1552071, 1254070, 1552072, 1254040, 1552073, 1254039, 1552074, 1254054, 1552075, 1254022,
        1552076, 1254080, 1552077, 1254075, 1552078, 1254070, 1552079, 1254043, 1552080, 1254012, 1552081,
        1254068, 1552083, 1254052, 1552084, 1254072, 1552099, 1254013, 1552100, 1254017, 1552101, 1254018,
        1552102, 1254020, 1552103, 1254019, 1552109, 1254055, 1552110, 1254025, 1552111, 1254003, 1552112,
        1254006, 1552113, 1254010, 1552114, 1254068, 1552116, 1254011, 1552118, 1254056, 1552119, 1254026,
        1552120, 1254025, 1552123, 1254003, 1552124, 1254006, 1552125, 1254059, 1552127, 1254023, 1552128,
        1254025, 1552129, 1254027, 1552130, 1254028, 1552132, 1254026, 1552134, 1254026, 1552139, 1254044,
        1552141, 1254001, 1552142, 1254005, 1552143, 1254014, 1552144, 1254019, 1552151, 1254024, 1552152,
        1254029, 1552153, 1254079
    )
    private val OLD_FAN_REPLACEMENT: MutableMap<Int, Int> = HashMap()
    init {
        for (i in 0 until OLD_FAN_PAIRS.size step 2) {
            OLD_FAN_REPLACEMENT.put(OLD_FAN_PAIRS[i], OLD_FAN_PAIRS[i + 1])
        }
    }

    /**
    * The item to hand out instead of one the client can't build: an old fan becomes its Spirit Walker Fan,
    * anything else stays as it is.
     */
    @JvmStatic
    fun getClientSafeItemId(itemID: Int): Int {
        if (isWeaponKnownToClient(itemID)) {
            return itemID
        }
        return OLD_FAN_REPLACEMENT.getOrDefault(itemID, 1254000)
    }
    private val ZERO_SECONDARY_IDS: MutableSet<Int> = mutableSetOf(
        1723700, 1723701, 1723702
    )
    @JvmStatic
    fun isSecondary(itemID: Int): Boolean {
        val prefix = getItemPrefix(itemID)
        return prefix == EquipPrefix.SecondaryWeapon.getVal() || prefix == EquipPrefix.AstraSecondary.getVal()
    }
    @JvmStatic
    fun isZeroSecondary(itemId: Int): Boolean {
        return ZERO_SECONDARY_IDS.contains(itemId)
    }
    @JvmStatic
    fun isKatara(itemId: Int): Boolean {
        return getItemPrefix(itemId) == EquipPrefix.Katara.getVal()
    }
    @JvmStatic
    fun isShield(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Shield.getVal()
    }
    @JvmStatic
    fun isAccessory(itemID: Int): Boolean {
        return (itemID >= 1010000 && itemID < 1040000) || (itemID >= 1122000 && itemID < 1153000) ||
                (itemID >= 1112000 && itemID < 1113000) || (itemID >= 1670000 && itemID < 1680000)
    }
    @JvmStatic
    fun isFaceAccessory(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.FaceAccessory.getVal()
    }
    @JvmStatic
    fun isEyeAccessory(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.EyeAccessory.getVal()
    }
    @JvmStatic
    fun isEarrings(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Earrings.getVal()
    }
    @JvmStatic
    fun isTop(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Top.getVal()
    }
    @JvmStatic
    fun isOverall(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Overall.getVal()
    }
    @JvmStatic
    fun isBottom(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Bottom.getVal()
    }
    @JvmStatic
    fun isShoe(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Shoes.getVal()
    }
    @JvmStatic
    fun isGlove(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Gloves.getVal()
    }
    @JvmStatic
    fun isCape(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Cape.getVal()
    }
    @JvmStatic
    fun isArmor(itemID: Int): Boolean {
        return !isAccessory(itemID) && !isWeapon(itemID) && !isBadge(itemID) && !isMechanicalHeart(itemID)
    }
    @JvmStatic
    fun isRing(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Ring.getVal()
    }

    /**
    * Friendship Rings are the client's 11128xx rings and Couple Rings its 11120xx ones (the wedding, engagement and
    * bounty rings in those ranges aren't cash items, so the Cash Shop never sells them as either).
     */
    private const val FRIENDSHIP_RING_GROUP: Int = 11128
    private const val COUPLE_RING_GROUP: Int = 11120
    private const val RING_GROUP_SIZE: Int = 100
    @JvmStatic
    fun isFriendshipRing(itemID: Int): Boolean {
        return itemID / RING_GROUP_SIZE == FRIENDSHIP_RING_GROUP
    }
    @JvmStatic
    fun isCoupleRing(itemID: Int): Boolean {
        return itemID / RING_GROUP_SIZE == COUPLE_RING_GROUP
    }
    @JvmStatic
    fun isPendant(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Pendant.getVal()
    }
    @JvmStatic
    fun isBelt(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Belt.getVal()
    }
    @JvmStatic
    fun isMedal(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Medal.getVal()
    }
    @JvmStatic
    fun isShoulder(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Shoulder.getVal()
    }
    @JvmStatic
    fun isPocketItem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.PocketItem.getVal()
    }
    @JvmStatic
    fun isMonsterBook(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.MonsterBook.getVal()
    }
    @JvmStatic
    fun isBadge(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Badge.getVal()
    }

    /** Quanah's badge from Black Mage (Hard/Extreme): up to 22 stars, and unlike other badges its stars add ATT. */
    const val INSPECTORS_MAPAE: Int = 1182311

    /** GMS: Star Force on a badge adds stats but no ATT or Magic ATT, except on Inspector's Mapae. */
    @JvmStatic
    fun isNoStarForceAttBadge(itemID: Int): Boolean {
        return isBadge(itemID) && itemID != INSPECTORS_MAPAE
    }
    @JvmStatic
    fun isEmblem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Emblem.getVal()
    }
    @JvmStatic
    fun isTotem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Totem.getVal()
    }
    @JvmStatic
    fun isAndroid(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.Android.getVal()
    }
    @JvmStatic
    fun isMechanicalHeart(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.MechanicalHeart.getVal()
    }
    private const val BURNING_REBIRTH_FLAME_FIRST: Int = 2536001
    const val BURNING_REBIRTH_FLAME_LAST: Int = 2536006
    @JvmStatic
    fun isRebirthFlame(itemId: Int): Boolean {
        return isClassicRebirthFlame(itemId) || isBurningRebirthFlame(itemId)
    }

    /** The 20487xx flames (their stack size is capped at 100 on load). */
    @JvmStatic
    fun isClassicRebirthFlame(itemId: Int): Boolean {
        return itemId >= 2048700 && itemId < 2048800
    }

    /** v271 Karma Black, Burning, Karma Burning and Black Rebirth Flames (2536001-2536006); all keep/replace. */
    @JvmStatic
    fun isBurningRebirthFlame(itemId: Int): Boolean {
        return itemId >= BURNING_REBIRTH_FLAME_FIRST && itemId <= BURNING_REBIRTH_FLAME_LAST
    }
    @JvmStatic
    fun isNebulite(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 306
    }
    @JvmStatic
    fun isWeaponSlot(itemId: Int): Boolean {
        return isWeapon(itemId) || isSecondary(itemId)
    }
    @JvmStatic
    fun isDecentSkillItemOption(itemOption: Int): Boolean {
        return DECENT_SKILL_ITEM_OPTION.any { io -> io == itemOption }
    }
    @JvmStatic
    fun isDecentSkillSocketOption(socketOption: Int): Boolean {
        return DECENT_SKILL_SOCKET_OPTION.any { so -> so == socketOption }
    }
    @JvmStatic
    fun canEquipTypeHavePotential(itemid: Int): Boolean {
        return isRing(itemid) ||
                isPendant(itemid) ||
                isWeapon(itemid) ||
                isBelt(itemid) ||
                isHat(itemid) ||
                isFaceAccessory(itemid) ||
                isEyeAccessory(itemid) ||
                isOverall(itemid) ||
                isTop(itemid) ||
                isBottom(itemid) ||
                isShoe(itemid) ||
                isEarrings(itemid) ||
                isShoulder(itemid) ||
                isGlove(itemid) ||
                isEmblem(itemid) ||
                isBadge(itemid) ||
                isShield(itemid) ||
                isSecondary(itemid) ||
                isCape(itemid) ||
                isMechanicalHeart(itemid)
    }

    /** Potential a player can add or change: scrolls and cubes (info/fixedPotential keeps what the item came with). */
    @JvmStatic
    fun canEquipHavePotential(equip: Equip): Boolean {
        return canEquipTakePotential(equip) && !equip.getInfo().isFixedPotential()
    }

    /** Potential the item may carry at all, e.g. what a box gives it. */
    @JvmStatic
    fun canEquipTakePotential(equip: Equip): Boolean {
        return !equip.isCash() &&
                canEquipTypeHavePotential(equip.getItemId()) &&
                !equip.getInfo().isNoPotential() &&
                (equip.getInfo().getTuc() >= 1 || equip.getInfo().isTucIgnoreForPotential()
                        || isTucIgnoreItem(equip.getItemId()))
    }
    @JvmStatic
    fun canEquipHaveFlame(equip: Equip): Boolean {
        return !equip.isCash() && (isPendant(equip.getItemId()) ||
                (isWeapon(equip.getItemId()) && !isKatara(equip.getItemId()) && !isSecondary(equip.getItemId()) && !isShield(equip.getItemId())) ||
                isBelt(equip.getItemId()) ||
                isHat(equip.getItemId()) ||
                isFaceAccessory(equip.getItemId()) ||
                isEyeAccessory(equip.getItemId()) ||
                isOverall(equip.getItemId()) ||
                isTop(equip.getItemId()) ||
                isBottom(equip.getItemId()) ||
                isShoe(equip.getItemId()) ||
                isEarrings(equip.getItemId()) ||
                FlameRules.isFlameableException(equip.getItemId()) ||
                isGlove(equip.getItemId()) ||
                isCape(equip.getItemId()) ||
                isPocketItem(equip.getItemId()))
    }
    @JvmStatic
    fun canEquipGoldHammer(equip: Equip): Boolean {
        val defaultEquip = ItemData.getEquipInfoById(equip.getItemId())
        val maxHammers: Int = if (defaultEquip.isHasIUCMax()) defaultEquip.getIucMax().toInt() else MAX_HAMMER_SLOTS.toInt()
        return !(HORNTAIL_NECKLACE.contains(equip.getItemId()) ||
                equip.getIuc() >= maxHammers ||
                defaultEquip.getTuc() <= 0); /*No upgrade slots by default*/
    }
    @JvmStatic
    fun isGoldHammer(item: Item): Boolean {
        return getItemPrefix(item.getItemId()) == 247
    }

    /**
    * Golden Hammers (2470xxx; not Uwana Cell 2471000) are retired in GMS v271: every equip has the hammer slot built
    * in (EquipItemInfo.getFreshTuc), and using one gives Spell Traces instead ("This item is no longer in use ...
    * Use to obtain Spell Trace x24,000" for 100%, x240 per success %).
     */
    @JvmStatic
    fun isRetiredGoldenHammer(itemId: Int): Boolean {
        return itemId / 1000 == 2470
    }

    /** The Spell Traces a retired Golden Hammer gives: 240 per success % (2470000 has no success: 100%). */
    @JvmStatic
    fun getRetiredGoldenHammerTraces(itemId: Int): Int {
        val ii = ItemData.getItemInfoByID(itemId)
        val success: Int = if (ii == null) 100 else ii.getScrollStats().getOrDefault(net.swordie.ms.enums.ScrollStat.success, 100)
        return Math.max(1, success) * 240
    }
    @JvmStatic
    fun isAssistScroll(itemId: Int): Boolean {
        return isLuckyDayScroll(itemId) || isProtectionScroll(itemId) || isSafetyScroll(itemId)
    }
    @JvmStatic
    fun isLuckyDayScroll(itemId: Int): Boolean {
        return itemId / 1000 == 2530
    }
    @JvmStatic
    fun isProtectionScroll(itemId: Int): Boolean {
        return itemId / 1000 == 2531
    }
    @JvmStatic
    fun isSafetyScroll(itemId: Int): Boolean {
        return itemId / 1000 == 2532
    }
    @JvmStatic
    fun isRecoveryScroll(itemId: Int): Boolean {
        return itemId / 1000 == 2533
    }

    /**
    * Gets potential tier for a line.
    * Accounts prime lines too.
    *
    * @param line     Potential line.
    * @param grade    Our current potential grade.
    * @param settings the game settings of the item's world
     */
    @JvmStatic
    fun getLineTier(line: Int, grade: ItemGrade, settings: FeatureValues): ItemGrade {
        return getLineTier(line, grade, 0, false, settings)
    }

    /**
    * @param cubeId the cube rolling the line (see {@link #getCubeTierUpRates}), or 0 for a potential scroll or a
    *               revealed drop
     */
    @JvmStatic
    fun getLineTier(line: Int, grade: ItemGrade, cubeId: Int, bonus: Boolean, settings: FeatureValues): ItemGrade {
        if (line == 0
                || Util.succeedProp(getPrimeLineChance(cubeId, bonus, line, grade.getVal().toInt(), settings), 1_000_000)) {
            return grade
        }
        return ItemGrade.getOneTierLower(grade.getVal())
    }

    /**
    * @param settings the game settings of the item's world (its prime_line_chance)
    * @return chance in 1,000,000 for a 2nd or 3rd line to be of the item's own rank (KMS/GMS published rates)
     */
    @JvmStatic
    fun getPrimeLineChance(cubeId: Int, bonus: Boolean, line: Int, grade: Int, settings: FeatureValues): Int {
        val override = settings.getInt(ServerFeatures.Feature.PRIME_LINE_CHANCE)
        if (override > 0) {
            return override * 10_000
        }
        val rank = maxOf(1, minOf(4, ItemGrade.getHiddenGradeByVal(grade.toShort()).getVal())) - 1; /*0 rare .. 3 legendary*/
        val tier: IntArray? = if (cubeId == 0) null else getCubeTierUpRates(cubeId)
        var perRank: IntArray? = null
        if (bonus || tier == TIER_BONUS || tier == TIER_MESO_BONUS || tier == TIER_BONUS_OCCULT) {
            perRank = PRIME_BONUS
        } else if (tier == TIER_BLACK) {
            return if (line == 1) 200_000 else 50_000
        } else if (tier == TIER_OCCULT) {
            perRank = PRIME_OCCULT
        } else if (tier == TIER_CRAFTSMAN) {
            perRank = PRIME_CRAFTSMAN
        } else if (tier == TIER_MEISTER) {
            perRank = PRIME_MEISTER
        } else { /*Red and Glowing Cubes; scrolls and drops are taken as the Red Cube*/
            return if (line == 1) 100_000 else 10_000
        }
        return perRank[Math.min(rank, perRank.size - 1)]
    }
    private val PRIME_BONUS: IntArray = intArrayOf(
        19_608, 47_619, 19_608, 4_975
    )
    private val PRIME_OCCULT: IntArray = intArrayOf(
        999, 9_901
    )
    private val PRIME_CRAFTSMAN: IntArray = intArrayOf(
        166_667, 47_619, 11_858
    )
    private val PRIME_MEISTER: IntArray = intArrayOf(
        166_667, 79_994, 16_959, 1_996
    )

    /** @return chance (%) of a 3rd line when potential is added (scroll) or found on a drop */
    @JvmStatic
    fun getThirdLineChance(): Int {
        return THIRD_LINE_CHANCE
    }

    /** @return chance (%) of a 3rd line when a cube rerolls potential */
    @JvmStatic
    fun getCubeThirdLineChance(): Int {
        return THIRD_LINE_CHANCE
    }

    /**
    * Determines whether a nebulite can be mounted on an equip.
    *
    * @param equip    Equip item.
    * @param nebulite The nebulite to mount on the equip.
     */
    @JvmStatic
    fun nebuliteFitsEquip(equip: Equip, nebulite: Item): Boolean {
        val nebuliteId = nebulite.getItemId()
        val vals = ItemData.getItemInfoByID(nebuliteId).getScrollStats()
        if (vals.size == 0) {
            return true // no OptionType node -> Fits Everything
        }
        val type = ItemOptionType.getByVal(vals.getOrDefault(ScrollStat.optionType, 0))
        val equipId = equip.getItemId()
        when (type) {
            ItemOptionType.AnyEquip -> return true
            ItemOptionType.Weapon -> return isWeapon(equipId) || isShield(equipId) /*no emblems for nebs here*/
            ItemOptionType.AnyExceptWeapon -> return !isWeapon(equipId) && !isShield(equipId)
            ItemOptionType.ArmorExceptGlove -> return isBelt(equipId) || isHat(equipId) || isOverall(equipId) || isTop(equipId) || isBottom(equipId) || isShoe(equipId) || isCape(equipId)
            ItemOptionType.Accessory -> return isRing(equipId) || isPendant(equipId) || isFaceAccessory(equipId) || isEyeAccessory(equipId) || isEarrings(equipId) || isShoulder(equipId)
            ItemOptionType.Hat -> return isHat(equipId)
            ItemOptionType.Top -> return isTop(equipId) || isOverall(equipId)
            ItemOptionType.Bottom -> return isBottom(equipId) || isOverall(equipId)
            ItemOptionType.Glove -> return isGlove(equipId)
            ItemOptionType.Shoes -> return isShoe(equipId)
            else -> return false
        }
    }
    @JvmStatic
    fun getOptionsByEquip(equip: Equip, bonus: Boolean, grade: ItemGrade): MutableList<ItemOption> {
        val id = equip.getItemId()
        val data = ItemData.getEquipCubeItemOptions()
        var isUniqueOrHigher =
                grade == ItemGrade.HiddenUnique || grade == ItemGrade.Unique ||
                        grade == ItemGrade.HiddenLegendary || grade == ItemGrade.Legendary ||
                        grade == ItemGrade.UniqueBonusHidden || grade == ItemGrade.LegendaryBonusHidden

        // need a list, as we take a random item from it later on
        val res = data.filter(
                { io -> io.getOptionType() == ItemOptionType.AnyEquip.getVal() &&
                        io.hasMatchingGrade(grade.getVal()) && io.isBonus() == bonus })
                .toMutableList()

        if (isShield(id) || isSecondary(id)) {
            res.addAll(data.filter(
                    { io -> (io.getOptionType() == ItemOptionType.ArmorExceptGlove.getVal() || io.getOptionType() == ItemOptionType.Weapon.getVal())
                            && io.hasMatchingGrade(grade.getVal())
                            && io.isBonus() == bonus
                            && io.getId() != 42060 /*Armor's Crit Damage (Secondary Specific Filter)*/ }).toMutableSet())
        } else if (isWeapon(id)) {
            res.addAll(data.filter(
                    { io -> io.getOptionType() == ItemOptionType.Weapon.getVal()
                            && io.hasMatchingGrade(grade.getVal())
                            && io.isBonus() == bonus }).toMutableSet())
        } else if (isEmblem(id)) {
            res.addAll(data.filter(
                    { io -> io.getOptionType() == ItemOptionType.Weapon.getVal()
                            && io.hasMatchingGrade(grade.getVal())
                            && io.isBonus() == bonus
                            && io.getString()?.contains("Boss") != true /*(Emblem Specific Filter)*/ }).toMutableSet())
        } else {
            res.addAll(data.filter(
                    { io -> io.getOptionType() == ItemOptionType.AnyExceptWeapon.getVal()
                            && io.hasMatchingGrade(grade.getVal()) && io.isBonus() == bonus })
                    .toMutableSet())
            if (isRing(id) || isPendant(id) || isFaceAccessory(id) || isEyeAccessory(id) || isEarrings(id)) {
                res.addAll(data.filter(
                        { io -> io.getOptionType() == ItemOptionType.Accessory.getVal()
                                && io.hasMatchingGrade(grade.getVal()) && io.isBonus() == bonus })
                        .toMutableSet())
            } else {
                if (isHat(id)) {
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.Hat.getVal()
                                    && io.hasMatchingGrade(grade.getVal()) && io.isBonus() == bonus })
                            .toMutableSet())
                }
                if (isTop(id) || isOverall(id)) {
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.Top.getVal()
                                    && io.hasMatchingGrade(grade.getVal())
                                    && io.isBonus() == bonus }).toMutableSet())
                }
                if (isBottom(id)) {
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.Bottom.getVal()
                                    && io.hasMatchingGrade(grade.getVal())
                                    && io.isBonus() == bonus }).toMutableSet())
                }
                if (isShoe(id)) {
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.Shoes.getVal()
                                    && io.hasMatchingGrade(grade.getVal())
                                    && io.isBonus() == bonus }).toMutableSet())
                }
                if (isGlove(id)) {
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.Glove.getVal()
                                    && io.hasMatchingGrade(grade.getVal())
                                    && io.isBonus() == bonus
                                    && io.getString()?.contains("Auto Steal") != true }).toMutableSet())

                    if (isUniqueOrHigher) {
                        res.addAll(data.filter({ io -> (io.getOptionType() == ItemOptionType.ArmorExceptGlove.getVal())
                                        && io.hasMatchingGrade(grade.getVal())
                                        && io.isBonus() == bonus
                                        && io.getId() != 42060 /*Bonus - Armor's 1% Crit Damage (Glove Specific Filter)*/ }).toMutableList())
                    }
                } else if (isArmor(id) || isShoulder(id) || isBelt(id)) {
                    // gloves are not counted for this one
                    res.addAll(data.filter(
                            { io -> io.getOptionType() == ItemOptionType.ArmorExceptGlove.getVal()
                                    && io.hasMatchingGrade(grade.getVal())
                                    && io.isBonus() == bonus }).toMutableSet())
                }
            }
        }
        return res
                .filter({ io -> io.getReqLevel() <= equip.getReqLevel() + equip.getiIncReq() })
                .toMutableList()
    }
    @JvmStatic
    fun getWeightedOptionsByEquip(equip: Equip, bonus: Boolean, line: Int, settings: FeatureValues): MutableList<Int> {
        return getWeightedOptionsByEquip(equip, bonus, line, 0, settings)
    }

    /** @param settings the game settings of the item's world: its prime line chance picks the line's rank */
    @JvmStatic
    fun getWeightedOptionsByEquip(equip: Equip, bonus: Boolean, line: Int, cubeId: Int, settings: FeatureValues): MutableList<Int> {
        val grade = getLineTier(line, ItemGrade.getGradeByVal(if (bonus) equip.getBonusGrade().toInt() else equip.getBaseGrade().toInt())!!,
                cubeId, bonus, settings)
        val cacheKey = WeightedItemOptionKey(equip.getItemId(), bonus, grade)
        val cached = weightedItemOptionsCache.get(cacheKey)
        if (cached != null) {
            return cached
        }

        val res: MutableList<Int> = ArrayList()
        val data = getOptionsByEquip(equip, bonus, grade)
        for (io in data) {
            for (i in 0 until io.getWeight()) {
                res.add(io.getId())
            }
        }
        weightedItemOptionsCache.put(cacheKey, res)
        return res
    }
    @JvmStatic
    fun getRandomOption(equip: Equip, bonus: Boolean, line: Int, settings: FeatureValues): Int {
        val data = getWeightedOptionsByEquip(equip, bonus, line, settings)
        return data.get(Util.getRandom(data.size))
    }
    @JvmStatic
    fun isCube(id: Int): Boolean {
        return id == RED_CUBE || id == BLACK_CUBE || id == OCCULT_CUBE || id == CRAFTSMAN_CUBE || id == MEISTER_CUBE
                || id == BONUS_POT_CUBE || id == SPECIAL_BONUS_POT_CUBE || id == WHITE_BONUS_POT_CUBE
                || id == GLOWING_CUBE || id == BRIGHT_CUBE || id == BONUS_GLOWING_CUBE || id == BONUS_BRIGHT_CUBE
                || (id / 100 == 27100) || (id / 100 == 27110) /*2710xxx Mystical/Hard/Solid, 2711xxx Occult/etc*/
                || id / 1000 == 2730; /*Use-tab bonus potential cubes*/
    }
    @JvmStatic
    fun isTitle(id: Int): Boolean {
        return getItemPrefix(id) == TITLE_PREFIX
    }
    @JvmStatic
    fun isCustomTitle(id: Int): Boolean {
        return id == CUSTOM_TITLE_ITEM_ID || id == CUSTOM_BOOST_TITLE_ITEM_ID
    }
    @JvmStatic
    fun isAPResetItem(id: Int): Boolean {
        return id / 1000 == 2501 || id == 5050100
    }
    @JvmStatic
    fun isAPChangeItem(id: Int): Boolean {
        return id == 2502000 || id == 5050000
    }
    @JvmStatic
    fun isCirculatorItem(id: Int): Boolean {
        return id / 1000 == 2702 || id == 5062800 || id == 5062801
    }
    private val CIRCULATORS: Supplier<MutableMap<Int, DataTable.Row>> = DataTable.cached("circulators",
        { t: DataTable -> t.rows().associateBy({ r: DataTable.Row -> r.i("itemId") }, { r: DataTable.Row -> r }).toMutableMap() })

    /** The rank a Circulator resets the Inner Ability to (resources/data/circulators.tsv), null when it rolls one. */
    @JvmStatic
    fun getCirculatorTargetGrade(id: Int): CharPotGrade? {
        val row = CIRCULATORS.get().get(id)
        return if (row == null || row.str("kind") != "rank") null else CharPotGrade.valueOf(row.str("grade"))
    }

    /** Chaos and Black Circulators: the same abilities and ranks with new values. */
    @JvmStatic
    fun isValueCirculator(id: Int): Boolean {
        val row = CIRCULATORS.get().get(id)
        return row != null && row.str("kind") == "values"
    }

    /** Miracle Circulator: a normal reset whose lines all get the top value of their rank. */
    @JvmStatic
    fun isTopValueCirculator(id: Int): Boolean {
        val row = CIRCULATORS.get().get(id)
        return row != null && row.str("kind") == "top"
    }

    // rank-up chances per million from Rare, Epic, Unique (GMS published rates); fewer entries = lower rank cap
    private val TIER_RED: IntArray = intArrayOf(
        60_000, 18_000, 3_000
    )
    private val TIER_BLACK: IntArray = intArrayOf(
        150_000, 35_000, 12_000
    )
    private val TIER_BONUS: IntArray = intArrayOf(
        47_619, 19_608, 4_975
    )
    private val TIER_MESO_BONUS: IntArray = intArrayOf(
        23_810, 9_804, 4_975
    )
    private val TIER_OCCULT: IntArray = intArrayOf(
        9_901
    )
    private val TIER_BONUS_OCCULT: IntArray = intArrayOf(
        23_810
    )
    private val TIER_CRAFTSMAN: IntArray = intArrayOf(
        47_619, 11_858
    )
    private val TIER_MEISTER: IntArray = intArrayOf(
        79_994, 16_959, 1_996
    )
    private val TIER_NONE: IntArray = intArrayOf(

    )

    /**
    * @param id a cube, or -1 / -2 for the Enhance window's meso reset of the potential / bonus potential
    * @return per-million rank-up chances from Rare, Epic, Unique; the cube can't raise the rank past its last entry
     */
    @JvmStatic
    fun getCubeTierUpRates(id: Int): IntArray {
        when (id) {
            -1, BLACK_CUBE, BRIGHT_CUBE -> return TIER_BLACK
            -2 -> return TIER_MESO_BONUS
            RED_CUBE, GLOWING_CUBE -> return TIER_RED
            BONUS_POT_CUBE, SPECIAL_BONUS_POT_CUBE, WHITE_BONUS_POT_CUBE, BONUS_GLOWING_CUBE, BONUS_BRIGHT_CUBE -> return TIER_BONUS
        }
        val name = net.swordie.ms.loaders.StringData.getItemStringById(id)
        if (name == null) {
            return TIER_NONE
        }
        var bonus = name.contains("Bonus")
        if (name.contains("Bright")) {
            return if (bonus) TIER_BONUS else TIER_BLACK
        } else if (name.contains("Glowing")) {
            return if (bonus) TIER_BONUS else TIER_RED
        } else if (name.contains("Occult") || name.contains("Mystical")) {
            return if (bonus) TIER_BONUS_OCCULT else TIER_OCCULT
        } else if (name.contains("Master Craftsman") || name.contains("Hard Cube")) {
            return TIER_CRAFTSMAN
        } else if (name.contains("Meister") || name.contains("Solid Cube")) {
            return TIER_MEISTER
        }
        return TIER_NONE
    }

    /**
    * @param hiddenGrade 1 rare .. 4 legendary
    * @param settings    the game settings of the item's world (its luck_boost)
    * @return the per-million chance this cube ranks the item up
     */
    @JvmStatic
    fun getTierUpChance(id: Int, hiddenGrade: Int, settings: FeatureValues): Int {
        val rates: IntArray = getCubeTierUpRates(id)
        return if (hiddenGrade >= 1 && hiddenGrade <= rates.size) GameConstants.boosted(rates[hiddenGrade - 1], 1_000_000, settings) else 0
    }

    /** @return whether this cube can be used at this (hidden) grade: Occult up to Epic, Master Craftsman's to Unique */
    @JvmStatic
    fun canCubeGrade(id: Int, hiddenGrade: Int): Boolean {
        val n = getCubeTierUpRates(id).size
        return n == 0 || n == 3 || hiddenGrade <= n + 1
    }
    private val genericEquipScrollCache: MutableMap<Int, Boolean> = ConcurrentHashMap()
    private val GENERIC_EQUIP_SCROLL_NAME: Pattern = Pattern.compile("^(Dark [Ss]croll|Scroll|Tablet) for .*")

    /**
    * The plain equipment scrolls: "Scroll for Earring for DEX 100%", "Dark Scroll for Two-Handed Axe for ATT 30%",
    * "Tablet for ...". Special scrolls (chaos, clean slate, potential, flames, event scrolls like "Legends Scroll
    * for ...") are not.
     */
    /**
    * Profession crafting recipes (2510000-2512999: Smithing, Accessory Crafting, Alchemy) and the items that give a
    * random one (Mystery Recipe, Coded Weapon/Armor Recipe, Recipe Gift).
     */
    @JvmStatic
    fun isCraftingRecipe(itemId: Int): Boolean {
        return (itemId >= 2510000 && itemId <= 2512999) || itemId == 2028062 || itemId == 2028105
                || itemId == 2028106 || itemId == 2430370 || itemId == 2434989 || itemId == 2435852
    }

    /** Throwing stars, arrows (bow and crossbow) and bullets. */
    @JvmStatic
    fun isProjectile(itemId: Int): Boolean {
        return isThrowingStar(itemId) || isBowArrow(itemId) || isXBowArrow(itemId) || isBullet(itemId)
    }
    @JvmStatic
    fun isGenericEquipScroll(itemId: Int): Boolean {
        if (itemId < 2040000 || itemId > 2048999) {
            return false
        }
        val cached = genericEquipScrollCache.get(itemId)
        if (cached != null) {
            return cached
        }
        val name = net.swordie.ms.loaders.StringData.getItemStringById(itemId)
        if (name == null) {
            return false; /*names not loaded (yet): don't remember the answer*/
        }
        val generic = GENERIC_EQUIP_SCROLL_NAME.matcher(name.trim()).matches()
        genericEquipScrollCache.put(itemId, generic)
        return generic
    }
    @JvmStatic
    fun isEquip(id: Int): Boolean {
        return id / 1000000 == 1
    }
    @JvmStatic
    fun isClaw(id: Int): Boolean {
        return getItemPrefix(id) == 147
    }
    @JvmStatic
    fun isBow(id: Int): Boolean {
        return getItemPrefix(id) == 145
    }
    @JvmStatic
    fun isXBow(id: Int): Boolean {
        return getItemPrefix(id) == 146
    }
    @JvmStatic
    fun isGun(id: Int): Boolean {
        return getItemPrefix(id) == 149
    }
    @JvmStatic
    fun isXBowArrow(id: Int): Boolean {
        return id / 1000 == 2061
    }
    @JvmStatic
    fun getInvTypeByItemID(itemID: Int): InvType? {
        if (isEquip(itemID)) {
            return InvType.EQUIP
        } else {
            val ii = ItemData.getItemInfoByID(itemID)
            if (ii == null) {
                return null
            }
            return ii.getInvType()
        }
    }
    @JvmStatic
    fun getRechargeablesList(): MutableSet<Int> {
        val itemList: MutableSet<Int> = HashSet()
        // all throwing stars
        for (i in 2070000..2070016) {
            itemList.add(i)
        }
        itemList.add(2070018)
        itemList.add(2070019)
        itemList.add(2070023)
        itemList.add(2070024)
        itemList.add(2070026)
        // all bullets
        for (i in 2330000..2330007) {
            itemList.add(i)
        }
        itemList.add(2330008)
        itemList.add(2330016)
        itemList.add(2331000)
        itemList.add(2332000)
        return itemList
    }
    @JvmStatic
    fun isRechargable(itemId: Int): Boolean {
        return isThrowingStar(itemId) || isBullet(itemId) /*|| isBowArrow(itemId) || isXBowArrow(itemId)*/
    }
    @JvmStatic
    fun isMasteryBook(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 229
    }
    @JvmStatic
    fun isPet(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 500
    }
    @JvmStatic
    fun isSoulEnchanter(itemID: Int): Boolean {
        return itemID / 1000 == 2590
    }
    @JvmStatic
    fun isSoul(itemID: Int): Boolean {
        return itemID / 1000 == 2591
    }
    @JvmStatic
    fun isPotentSoul(itemId: Int): Boolean {
        when (itemId) {
            2591060, 2591070, 2591080, 2591137, 2591145, 2591160, 2591176, 2591184, 2591199, 2591215,
            2591230, 2591246, 2591261, 2591277, 2591293, 2591302, 2591311, 2591320, 2591329, 2591338,
            2591347, 2591355, 2591363, 2591371, 2591379, 2591388, 2591397, 2591406, 2591415, 2591424,
            2591433, 2591441, 2591449, 2591457, 2591465, 2591473, 2591481, 2591514, 2591523, 2591549,
            2591558, 2591569, 2591578, 2591587, 2591596, 2591607, 2591637, 2591646, 2591656, 2591665,
            2591673, 2591682 -> return true
        }
        return false
    }
    @JvmStatic
    fun isCleverSoul(itemId: Int): Boolean {
        when (itemId) {
            2591012, 2591019, 2591026, 2591033, 2591040, 2591047, 2591057, 2591067, 2591077, 2591091,
            2591098, 2591105, 2591112, 2591119, 2591126, 2591134, 2591142, 2591150, 2591157, 2591166,
            2591173, 2591181, 2591189, 2591196, 2591205, 2591212, 2591220, 2591227, 2591236, 2591243,
            2591251, 2591258, 2591267, 2591274, 2591290, 2591299, 2591308, 2591317, 2591326, 2591335,
            2591344, 2591352, 2591360, 2591368, 2591376, 2591385, 2591394, 2591403, 2591412, 2591421,
            2591430, 2591438, 2591454, 2591462, 2591470, 2591478, 2591511, 2591520, 2591530, 2591546,
            2591555, 2591566, 2591575, 2591584, 2591593, 2591604, 2591613, 2591622, 2591634, 2591643,
            2591653, 2591662, 2591670, 2591679 -> return true
        }
        return false
    }
    @JvmStatic
    fun isBeefySoul(itemId: Int): Boolean {
        when (itemId) {
            2591010, 2591017, 2591024, 2591031, 2591038, 2591045, 2591055, 2591065, 2591075, 2591089,
            2591096, 2591103, 2591110, 2591117, 2591124, 2591132, 2591140, 2591148, 2591155, 2591164,
            2591171, 2591179, 2591187, 2591194, 2591203, 2591210, 2591218, 2591225, 2591234, 2591241,
            2591249, 2591256, 2591265, 2591272, 2591288, 2591297, 2591306, 2591315, 2591324, 2591333,
            2591342, 2591350, 2591358, 2591366, 2591374, 2591383, 2591392, 2591401, 2591410, 2591419,
            2591428, 2591436, 2591444, 2591452, 2591460, 2591468, 2591476, 2591509, 2591518, 2591528,
            2591544, 2591553, 2591564, 2591573, 2591582, 2591591, 2591602, 2591611, 2591620, 2591632,
            2591641, 2591651, 2591660, 2591668, 2591677 -> return true
        }
        return false
    }
    @JvmStatic
    fun isRadiantSoul(itemId: Int): Boolean {
        when (itemId) {
            2591051, 2591061, 2591071, 2591081, 2591130, 2591138, 2591146, 2591161, 2591177, 2591185,
            2591200, 2591216, 2591231, 2591247, 2591262, 2591278, 2591294, 2591303, 2591312, 2591321,
            2591330, 2591339, 2591348, 2591356, 2591364, 2591372, 2591380, 2591389, 2591398, 2591407,
            2591416, 2591425, 2591434, 2591442, 2591450, 2591458, 2591466, 2591474, 2591482, 2591515,
            2591524, 2591550, 2591559, 2591570, 2591579, 2591588, 2591597, 2591608, 2591617, 2591626,
            2591638, 2591647, 2591657, 2591666, 2591674, 2591683 -> return true
        }
        return false
    }
    @JvmStatic
    fun isFortuitousSoul(itemId: Int): Boolean {
        when (itemId) {
            2591013, 2591020, 2591027, 2591034, 2591041, 2591048, 2591058, 2591068, 2591078, 2591092,
            2591099, 2591106, 2591113, 2591120, 2591127, 2591135, 2591143, 2591151, 2591158, 2591167,
            2591174, 2591182, 2591190, 2591197, 2591206, 2591213, 2591221, 2591228, 2591237, 2591244,
            2591252, 2591259, 2591268, 2591275, 2591291, 2591300, 2591309, 2591318, 2591327, 2591336,
            2591345, 2591353, 2591361, 2591369, 2591377, 2591386, 2591395, 2591404, 2591413, 2591422,
            2591431, 2591439, 2591447, 2591455, 2591463, 2591471, 2591479, 2591512, 2591521, 2591531,
            2591547, 2591556, 2591567, 2591576, 2591585, 2591594, 2591605, 2591614, 2591623, 2591635,
            2591644, 2591654, 2591663, 2591671, 2591680 -> return true
        }
        return false
    }
    @JvmStatic
    fun isHeartySoul(itemId: Int): Boolean {
        when (itemId) {
            2591014, 2591021, 2591028, 2591035, 2591042, 2591052, 2591062, 2591072, 2591082, 2591093,
            2591100, 2591107, 2591114, 2591121, 2591131, 2591139, 2591147, 2591152, 2591162, 2591168,
            2591178, 2591186, 2591191, 2591201, 2591207, 2591217, 2591222, 2591232, 2591238, 2591248,
            2591253, 2591263, 2591269, 2591279, 2591295, 2591304, 2591313, 2591322, 2591331, 2591340,
            2591349, 2591357, 2591365, 2591373, 2591381, 2591390, 2591399, 2591408, 2591417, 2591426,
            2591435, 2591443, 2591451, 2591459, 2591467, 2591475, 2591483, 2591516, 2591525, 2591532,
            2591551, 2591560, 2591571, 2591580, 2591589, 2591598, 2591609, 2591618, 2591627, 2591639,
            2591648, 2591658, 2591667, 2591675, 2591684 -> return true
        }
        return false
    }
    @JvmStatic
    fun isSwiftSoul(itemId: Int): Boolean {
        when (itemId) {
            2591011, 2591018, 2591025, 2591032, 2591039, 2591046, 2591056, 2591066, 2591076, 2591090,
            2591097, 2591104, 2591111, 2591118, 2591125, 2591133, 2591141, 2591149, 2591156, 2591165,
            2591172, 2591180, 2591188, 2591195, 2591204, 2591211, 2591219, 2591226, 2591235, 2591242,
            2591250, 2591257, 2591266, 2591273, 2591289, 2591298, 2591307, 2591316, 2591325, 2591334,
            2591343, 2591351, 2591359, 2591367, 2591375, 2591384, 2591393, 2591402, 2591411, 2591420,
            2591429, 2591437, 2591445, 2591446, 2591453, 2591461, 2591469, 2591477, 2591510, 2591519,
            2591529, 2591545, 2591554, 2591565, 2591574, 2591583, 2591592, 2591603, 2591612, 2591621,
            2591633, 2591642, 2591652, 2591661, 2591669, 2591678 -> return true
        }
        return false
    }
    @JvmStatic
    fun isFlashySoul(itemId: Int): Boolean {
        when (itemId) {
            2591016, 2591023, 2591030, 2591037, 2591044, 2591049, 2591059, 2591069, 2591079, 2591095,
            2591102, 2591109, 2591116, 2591123, 2591128, 2591136, 2591144, 2591154, 2591159, 2591170,
            2591175, 2591183, 2591193, 2591198, 2591209, 2591214, 2591224, 2591229, 2591240, 2591245,
            2591255, 2591260, 2591271, 2591276, 2591292, 2591301, 2591310, 2591319, 2591328, 2591337,
            2591346, 2591354, 2591362, 2591370, 2591378, 2591387, 2591396, 2591405, 2591414, 2591423,
            2591432, 2591440, 2591448, 2591456, 2591464, 2591472, 2591480, 2591513, 2591522, 2591534,
            2591548, 2591557, 2591568, 2591577, 2591586, 2591595, 2591606, 2591615, 2591624, 2591636,
            2591645, 2591655, 2591664, 2591672, 2591681, 2591692 -> return true
        }
        return false
    }
    @JvmStatic
    fun isMagnificent(itemId: Int): Boolean {
        when (itemId) {
            2591085, 2591086, 2591087, 2591088, 2591163, 2591202, 2591233, 2591264, 2591296, 2591305,
            2591314, 2591323, 2591332, 2591341, 2591391, 2591400, 2591409, 2591418, 2591427, 2591484,
            2591485, 2591486, 2591517, 2591552, 2591561, 2591572, 2591581, 2591590, 2591610, 2591619,
            2591640, 2591659, 2591676, 2591696, 2591697, 2591698 -> return true
        }
        return false
    }
    @JvmStatic
    fun isAmpleSoul(itemId: Int): Boolean {
        when (itemId) {
            2591015, 2591022, 2591029, 2591036, 2591043, 2591094, 2591101, 2591108, 2591115, 2591122,
            2591153, 2591169, 2591192, 2591208, 2591223, 2591239, 2591254, 2591270, 2591533 -> return true
        }
        return false
    }
    @JvmStatic
    fun getSoulOptionFromSoul(itemId: Int): Short {
        if (SoulWeaponData.isMagnificentSoul(itemId)) {
            return SoulWeaponData.getRandomMagnificentLine(itemId).toShort(); /*one of seven lines, like official*/
        }
        // by the soul's name first: the lists below miss some souls (Gigatoad) and have one wrong (Clever Crimson Queen)
        val name = StringData.getItemStringById(itemId)
        if (name != null) {
            val prefix = name.trim().split(" ")[0]
            when (prefix) {
                "Beefy" -> return 32001
                "Swift" -> return 32002
                "Clever" -> return 32003
                "Fortuitous" -> return 32004
                "Hearty" -> return 32005
                "Potent" -> return 32011
                "Radiant" -> return 32012
                "Flashy" -> return 32086
                else -> { /*default: break */ }
            }
        }
        if (isPotentSoul(itemId)) {
            return 32011
        }
        if (isCleverSoul(itemId)) {
            return 32003
        }
        if (isBeefySoul(itemId)) {
            return 32001
        }
        if (isRadiantSoul(itemId)) {
            return 32012
        }
        if (isFortuitousSoul(itemId)) {
            return 32004
        }
        if (isFlashySoul(itemId)) {
            return 0
        }
        if (isHeartySoul(itemId)) {
            return 32005
        }
        if (isSwiftSoul(itemId)) {
            return 32002
        }

        return 0
    }
    @JvmStatic
    fun getRandomSoulOption(): Int {
        return Util.getRandomFromCollection(soulPotList)!!
    }
    @JvmStatic
    fun isMobCard(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 238
    }
    @JvmStatic
    fun isCollisionLootItem(itemID: Int): Boolean {
        when (itemID) {
            GameConstants.BLUE_EXP_ORB_ID, GameConstants.PURPLE_EXP_ORB_ID, GameConstants.RED_EXP_ORB_ID,
            GameConstants.GOLD_EXP_ORB_ID, GameConstants.ELITE_CHAMPION_ORB -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isExpOrb(itemId: Int): Boolean {
        return itemId == GameConstants.BLUE_EXP_ORB_ID /*Blue*/
                || itemId == GameConstants.PURPLE_EXP_ORB_ID /*Purple*/
                || itemId == GameConstants.RED_EXP_ORB_ID /*Red*/
                || itemId == GameConstants.GOLD_EXP_ORB_ID /*Gold*/

                || itemId == GameConstants.ELITE_CHAMPION_ORB
    }
    @JvmStatic
    fun isUpgradable(itemID: Int): Boolean {
        val bodyPart = BodyPart.getByVal(getBodyPartFromItem(itemID, 2))
        // Astra secondaries take N-star enhancements (Character.wz onlyUpgrade); other secondaries take nothing
        if (bodyPart == null || (isSecondary(itemID) && getItemPrefix(itemID) != EquipPrefix.AstraSecondary.getVal())) {
            return false
        }
        when (bodyPart) {
            BodyPart.Ring1, BodyPart.Ring2, BodyPart.Ring3, BodyPart.Ring4, BodyPart.Pendant, BodyPart.ExtendedPendant, BodyPart.Weapon, BodyPart.Belt, BodyPart.Hat, BodyPart.FaceAccessory, BodyPart.EyeAccessory, BodyPart.Top, BodyPart.Bottom, BodyPart.Shoes, BodyPart.Earrings, BodyPart.Shoulder, BodyPart.Gloves, BodyPart.Badge, BodyPart.Shield, BodyPart.Cape, BodyPart.MechanicalHeart -> return true
            else -> return false
        }
    }

    /**
    * @param settings the game settings of the world the window is shown in: each new entry shows its odds with that
    *                 world's luck_boost
     */
    @JvmStatic
    fun getScrollUpgradeInfosByEquip(equip: Equip, settings: FeatureValues): MutableList<ScrollUpgradeInfo> {
        // not the most beautiful way to do this, but I'd like to think that it's pretty easy to understand
        val tuc = equip.getBaseStat(EquipBaseStat.tuc)
        val bp = BodyPart.getByVal(getBodyPartFromItem(equip.getItemId(), 0))
        val scrolls: MutableList<ScrollUpgradeInfo> = ArrayList()

        if (tuc > 0) {
            val rLevel = equip.getReqLevel() + equip.getiIncReq()
            val rJob = equip.getInfo().getrJob()
            val possibleStat: MutableSet<EnchantStat> = HashSet()
            var plusFromLevel: Int = 0
            var chances: IntArray? = null
            var attStats: IntArray = IntArray(0)
            var stat: IntArray? = null
            val armorHp: IntArray = intArrayOf(5, 20, 30, 70, 120)
            val armorDef: IntArray = intArrayOf(1, 2, 4, 7, 10)
            var armor = false
            if (bp == BodyPart.Weapon || bp == BodyPart.Shield || bp == BodyPart.MechanicalHeart) {
                plusFromLevel = if (rLevel >= 120) 2 else if (rLevel >= 60) 1 else 0
                if ((rJob.toInt() and RequiredJob.Warrior.getVal()) > 0) { /*warrior*/
                    possibleStat.add(EnchantStat.PAD)
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.MHP)
                } else if ((rJob.toInt() and RequiredJob.Magician.getVal()) > 0) { /*mage*/
                    possibleStat.add(EnchantStat.MAD)
                    possibleStat.add(EnchantStat.INT)
                } else if ((rJob.toInt() and RequiredJob.Bowman.getVal()) > 0) { /*bowman*/
                    possibleStat.add(EnchantStat.PAD)
                    possibleStat.add(EnchantStat.DEX)
                } else if ((rJob.toInt() and RequiredJob.Thief.getVal()) > 0 || (rJob.toInt() and RequiredJob.Pirate.getVal()) > 0) { /*thief/pirate*/
                    possibleStat.add(EnchantStat.PAD)
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.LUK)
                } else {
                    possibleStat.add(EnchantStat.PAD)
                    possibleStat.add(EnchantStat.MAD)
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.INT)
                    possibleStat.add(EnchantStat.LUK)
                    possibleStat.add(EnchantStat.MHP)
                }
                chances = intArrayOf(100, 70, 30, 15)
                attStats = intArrayOf(1, 2, 3, 5, 7, 9)
                stat = intArrayOf(0, 0, 1, 2, 3, 4)
            } else if (bp == BodyPart.Gloves) {
                plusFromLevel = if (rLevel <= 70) 0 else 1
                if ((rJob.toInt() and RequiredJob.Magician.getVal()) > 0) {
                    possibleStat.add(EnchantStat.MAD)
                } else {
                    possibleStat.add(EnchantStat.PAD)
                }
                possibleStat.add(EnchantStat.DEF)
                chances = intArrayOf(100, 70, 30)
                attStats = intArrayOf(0, 1, 2, 3)
                stat = intArrayOf(3, 0, 0, 0)
            } else if (ItemConstants.isAccessory(equip.getItemId())) {
                plusFromLevel = if (rLevel >= 120) 2 else if (rLevel >= 60) 1 else 0
                if ((rJob.toInt() and RequiredJob.Warrior.getVal()) > 0) { /*warrior*/
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.MHP)
                } else if ((rJob.toInt() and RequiredJob.Magician.getVal()) > 0) { /*mage*/
                    possibleStat.add(EnchantStat.INT)
                } else if ((rJob.toInt() and RequiredJob.Bowman.getVal()) > 0) { /*bowman*/
                    possibleStat.add(EnchantStat.DEX)
                } else if ((rJob.toInt() and RequiredJob.Thief.getVal()) > 0 || (rJob.toInt() and RequiredJob.Pirate.getVal()) > 0) { /*thief/pirate*/
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.LUK)
                } else {
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.INT)
                    possibleStat.add(EnchantStat.LUK)
                    possibleStat.add(EnchantStat.MHP)
                }
                chances = intArrayOf(100, 70, 30)
                stat = intArrayOf(1, 1, 2, 3, 5)
            } else {
                armor = true
                plusFromLevel = if (rLevel >= 120) 2 else if (rLevel >= 60) 1 else 0
                if ((rJob.toInt() and RequiredJob.Warrior.getVal()) > 0) { /*warrior*/
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.MHP)
                } else if ((rJob.toInt() and RequiredJob.Magician.getVal()) > 0) { /*mage*/
                    possibleStat.add(EnchantStat.INT)
                } else if ((rJob.toInt() and RequiredJob.Bowman.getVal()) > 0) { /*bowman*/
                    possibleStat.add(EnchantStat.DEX)
                } else if ((rJob.toInt() and RequiredJob.Thief.getVal()) > 0 || (rJob.toInt() and RequiredJob.Pirate.getVal()) > 0) { /*thief/pirate*/
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.LUK)
                } else {
                    possibleStat.add(EnchantStat.STR)
                    possibleStat.add(EnchantStat.DEX)
                    possibleStat.add(EnchantStat.INT)
                    possibleStat.add(EnchantStat.LUK)
                    possibleStat.add(EnchantStat.MHP)
                }
                chances = intArrayOf(100, 70, 30)
                stat = intArrayOf(1, 2, 3, 5, 7)
            }
            for (i in 0 until chances.size) { /*4 scroll tiers for weapons*/
                val tier = i + plusFromLevel
                val stats: TreeMap<EnchantStat, Int> = TreeMap()
                for (es in possibleStat) {
                    var statVal: Int = 0
                    if (es.isAttackType()) {
                        statVal = attStats[tier]
                    } else if (es.isHpOrMp()) {
                        statVal = stat[tier] * 50
                    } else {
                        statVal = stat[tier]
                    }
                    if (statVal != 0) {
                        stats.put(es, statVal)
                    }
                }
                if (armor) {
                    stats.put(EnchantStat.DEF, armorDef[tier] + stats.getOrDefault(EnchantStat.DEF, 0))
                    stats.put(EnchantStat.MHP, armorHp[tier] + stats.getOrDefault(EnchantStat.MHP, 0))
                }
                var title = chances[i].toString() + "% "
                title += if (bp == BodyPart.Weapon) "Attack" else "Stat"
                val sui = ScrollUpgradeInfo(i, title, SpellTraceScrollType.Normal, 0, stats,
                        BASE_ST_COST + rLevel * (tier + 1), chances[i], settings)
                scrolls.add(sui)
            }
        }
        if (equip.hasUsedSlots()) {
            scrolls.add(ScrollUpgradeInfo(4, "Innocence Scroll 30%",
                    SpellTraceScrollType.Innocence, INNOCENCE_OPTION_RESET_STARS, TreeMap<EnchantStat, Int>(), INNOCENCE_ST_COST, 30,
                    settings))
            // Clean Slate only when a failed slot can come back (else the traces would be spent for nothing)
            val base = ItemData.getEquipDeepCopy(equip.getItemId(), false)
            if (base != null && equip.getTuc() + equip.getCuc() < base.getTuc() + equip.getIuc()) {
                scrolls.add(ScrollUpgradeInfo(5, "Clean Slate Scroll 15%",
                        SpellTraceScrollType.CleanSlate, 0, TreeMap<EnchantStat, Int>(), CLEAN_SLATE_ST_COST, 15, settings))
            }
        }
        return scrolls
    }
    @JvmStatic
    fun isSymbol(itemId: Int): Boolean {
        return isArcaneSymbol(itemId) || isAuthenticForceSymbol(itemId) || isGrandSymbol(itemId)
    }
    @JvmStatic
    fun isArcaneSymbol(itemId: Int): Boolean {
        return itemId / 1000 == 1712
    }
    @JvmStatic
    fun isAuthenticForceSymbol(itemId: Int): Boolean {
        return itemId / 1000 == 1713
    }
    @JvmStatic
    fun isGrandSymbol(itemId: Int): Boolean {
        return itemId / 1000 == 1714
    }

    // items whose equip block carries the symbol fields (arc, exp, level)
    @JvmStatic
    fun hasSymbolBlock(itemId: Int): Boolean {
        return isSymbol(itemId)
    }

    // is_tuc_ignore_item(int nItemID)
    @JvmStatic
    fun isTucIgnoreItem(itemID: Int): Boolean {
        return (isSecondary(itemID) || isEmblem(itemID) || TUC_IGNORE_ITEMS.contains(itemID))
                || isShield(itemID)
    }
    @JvmStatic
    fun getPetSkillFromID(itemID: Int): PetSkill? {
        when (itemID) {
            5190000 -> return PetSkill.ITEM_PICKUP
            5190001 -> return PetSkill.AUTO_HP
            5190002 -> return PetSkill.EXPANDED_AUTO_MOVE
            5190003 -> return PetSkill.AUTO_MOVE
            5190004 -> return PetSkill.EXPIRED_PICKUP
            5190005 -> return PetSkill.IGNORE_ITEM
            5190006 -> return PetSkill.AUTO_MP
            5190007 -> return PetSkill.RECALL
            5190008 -> return PetSkill.AUTO_SPEAKING
            5190009 -> return PetSkill.AUTO_ALL_CURE
            5190010 -> return PetSkill.AUTO_BUFF
            5190011 -> return PetSkill.AUTO_FEED
            5190012 -> return PetSkill.FATTEN_UP
            5190013 -> return PetSkill.PET_SHOP
            5190014 -> return PetSkill.FATTEN_UP
            5191000 -> return PetSkill.ITEM_PICKUP
            5191001 -> return PetSkill.AUTO_HP
            5191002 -> return PetSkill.EXPANDED_AUTO_MOVE
            5191003 -> return PetSkill.ITEM_PICKUP
        }
        return null
    }

    // Gets the hardcoded starforce capacities Nexon introduced for equips above level 137.
    // The cap for stars is in GetHyperUpgradeCapacity (E8 ? ? ? ? 0F B6 CB 83 C4 0C, follow `call`),
    // therefore it needs to be manually implemented on the server side.
    // Nexon's decision was very poor, but will require client edits to revert.
    @JvmStatic
    fun getItemStarLimit(itemID: Int): Int {
        when (itemID) {
            1072870, 1082556, 1102623, 1132247 -> return 15
            1182060, 1182273, INSPECTORS_MAPAE -> return 22
        }
        return -1
    }
    @JvmStatic
    fun getEquippedSummonSkillItem(itemID: Int, job: Short): Int {
        when (itemID) {
            1112585 -> return (SkillConstants.getNoviceSkillRoot(job) * 10000) + 1085 /*Angelic Blessing*/
            1112586 -> return (SkillConstants.getNoviceSkillRoot(job) * 10000) + 1087 /*Dark Angelic Blessing*/
            1112594 -> return (SkillConstants.getNoviceSkillRoot(job) * 10000) + 1090 /*Snowdrop Angelic Blessing*/
            1112663 -> return (SkillConstants.getNoviceSkillRoot(job) * 10000) + 1179 /*White Angelic Blessing*/
            1112735 -> return 80001154 /*White Angelic Blessing 2*/
            1113020 -> return 80001262 /*Lightning God Ring*/
            1113173 -> return 80011178 /*Lightning God Ring 2; Heaven Rings*/
            1112932 -> return 80011149 /*Guard Ring*/
            1114232 -> return 80010067 /*Sun Ring*/
            1114233 -> return 80010068 /*Rain Ring*/
            1114234 -> return 80010069 /*Rainbow Ring*/
            1114235 -> return 80010070 /*Snow Ring*/
            1114236 -> return 80010071 /*Lightning Ring*/
            1114237 -> return 80010072 /*Wind Ring*/
        }
        return 0
    }
    @JvmStatic
    fun isRecipeOpenItem(itemID: Int): Boolean {
        return itemID / 10000 == 251
    }
    @JvmStatic
    fun isEtc(itemID: Int): Boolean {
        return itemID / 1000000 == 4
    }
    @JvmStatic
    fun isConsume(itemID: Int): Boolean {
        return itemID / 1000000 == 2
    }
    @JvmStatic
    fun isInstall(itemID: Int): Boolean {
        return itemID / 1000000 == 3
    }
    @JvmStatic
    fun isChair(itemID: Int): Boolean {
        return itemID / 10000 == 301
    }
    @JvmStatic
    fun isGroupChair(itemID: Int): Boolean {
        return itemID / 1000 == 3016
    }
    @JvmStatic
    fun isMachineArm(itemID: Int): Boolean {
        return itemID / 10000 == 162
    }
    @JvmStatic
    fun isMachineLeg(itemID: Int): Boolean {
        return itemID / 10000 == 163
    }
    @JvmStatic
    fun isBodyFrame(itemID: Int): Boolean {
        return itemID / 10000 == 164
    }
    @JvmStatic
    fun isTransistor(itemID: Int): Boolean {
        return itemID / 10000 == 165
    }
    @JvmStatic
    fun isHeart(itemID: Int): Boolean {
        return itemID / 10000 == 167
    }
    @JvmStatic
    fun isDragonMask(itemID: Int): Boolean {
        return itemID / 10000 == 194
    }
    @JvmStatic
    fun isDragonPendant(itemID: Int): Boolean {
        return itemID / 10000 == 195
    }
    @JvmStatic
    fun isDragonWings(itemID: Int): Boolean {
        return itemID / 10000 == 196
    }
    @JvmStatic
    fun isDragonTail(itemID: Int): Boolean {
        return itemID / 10000 == 197
    }
    @JvmStatic
    fun isCard(itemID: Int): Boolean {
        return itemID / 10000 == 135 && itemID - 1350000 >= 2100 && itemID - 1350000 < 2200
    }
    @JvmStatic
    fun isOrb(itemID: Int): Boolean {
        return itemID / 10000 == 135 && itemID - 1350000 >= 2400 && itemID - 1350000 < 2500
    }
    @JvmStatic
    fun isDragonSoul(itemID: Int): Boolean {
        return itemID / 10000 == 135 && itemID - 1350000 >= 2500 && itemID - 1350000 < 2600
    }
    @JvmStatic
    fun isSoulRing(itemID: Int): Boolean {
        return itemID / 10000 == 135 && itemID - 1350000 >= 2600 && itemID - 1350000 < 2700
    }
    @JvmStatic
    fun isMagnum(itemID: Int): Boolean {
        return itemID / 10000 == 135 && itemID - 1350000 >= 2700 && itemID - 1350000 < 2800
    }
    @JvmStatic
    fun isHeroMedal(itemID: Int): Boolean {
        return itemID / 10 == 135220
    }
    @JvmStatic
    fun isPaladinRosario(itemID: Int): Boolean {
        return itemID / 10 == 135221
    }
    @JvmStatic
    fun isDarkKnightChain(itemID: Int): Boolean {
        return itemID / 10 == 135222
    }
    @JvmStatic
    fun isFpBook(itemID: Int): Boolean {
        return itemID / 10 == 135223
    }
    @JvmStatic
    fun isIlBook(itemID: Int): Boolean {
        return itemID / 10 == 135224
    }
    @JvmStatic
    fun isClericBook(itemID: Int): Boolean {
        return itemID / 10 == 135225
    }
    @JvmStatic
    fun isBowmasterFeather(itemID: Int): Boolean {
        return itemID / 10 == 135226
    }
    @JvmStatic
    fun isCrossbowMasterThimble(itemID: Int): Boolean {
        return itemID / 10 == 135227
    }
    @JvmStatic
    fun isShadowerSheath(itemID: Int): Boolean {
        return itemID / 10 == 135228
    }
    @JvmStatic
    fun isNightlordPouch(itemID: Int): Boolean {
        return itemID / 10 == 135229
    }
    @JvmStatic
    fun isViperWristband(itemID: Int): Boolean {
        return itemID / 10 == 135290
    }
    @JvmStatic
    fun isCaptainSight(itemID: Int): Boolean {
        return itemID / 10 == 135291
    }
    @JvmStatic
    fun isCannonGunpowder(itemID: Int): Boolean {
        return itemID / 10 == 135292 || itemID / 10 == 135298
    }
    @JvmStatic
    fun isFanTassel(itemId: Int): Boolean {
        return itemId / 100 == 13538
    }
    @JvmStatic
    fun isBattleMageOrb(itemID: Int): Boolean {
        return itemID / 10 == 135295
    }
    @JvmStatic
    fun isWildHunterArrowHead(itemID: Int): Boolean {
        return itemID / 10 == 135296
    }
    @JvmStatic
    fun isAranPendulum(itemID: Int): Boolean {
        return itemID / 10 == 135293
    }
    @JvmStatic
    fun isEvanPaper(itemID: Int): Boolean {
        return itemID / 10 == 135294
    }
    @JvmStatic
    fun isCygnusGem(itemID: Int): Boolean {
        return itemID / 10 == 135297
    }
    @JvmStatic
    fun getConsumableMobDrops(level0: Int): MutableSet<DropInfo> {
        val level = minOf(100, (level0 / 20) * 20) // round it to the nearest 20th level + max of level 100
        return consumableDropsPerLevel.getOrDefault(level, HashSet())
    }
    @JvmStatic
    fun isFamiliarSkillItem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 286
    }
    @JvmStatic
    fun isRecoveryHPItem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 200
    }
    @JvmStatic
    fun isRecoveryCureItem(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 205
    }
    @JvmStatic
    fun isRecoveryItem(itemID: Int): Boolean {
        return isRecoveryCureItem(itemID) || isRecoveryHPItem(itemID)
    }
    @JvmStatic
    fun isScroll(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 204
    }
    @JvmStatic
    fun isInnocenceScroll(itemID: Int): Boolean {
        return itemID / 100 == 20496
    }
    @JvmStatic
    fun isSkillBook(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 229
    }
    @JvmStatic
    fun getRequiredArcaneSymbolExp(curLevel: Int): Int {
        if (curLevel == 0 || curLevel >= MAX_ARCANE_SYMBOL_LEVEL) {
            return 0
        }
        return curLevel * curLevel + 11
    }

    // v265 client symbol upgrade cost table (0x1400344a0): item -> {base, per level}
    private val SYMBOL_COST: MutableMap<Int, LongArray> = mutableMapOf(
        1712001 to longArrayOf(80000, 1000),
        1712002 to longArrayOf(100000, 1000),
        1712003 to longArrayOf(120000, 1000),
        1712004 to longArrayOf(140000, 1000),
        1712005 to longArrayOf(160000, 1000),
        1712006 to longArrayOf(180000, 1000),
        1713000 to longArrayOf(1320000, -60000),
        1713001 to longArrayOf(1500000, -60000),
        1713002 to longArrayOf(1680000, -60000),
        1713003 to longArrayOf(1860000, -60000),
        1713004 to longArrayOf(2040000, -60000),
        1713005 to longArrayOf(2220000, -60000),
        1714000 to longArrayOf(3980000, -60000),
    )
    const val MAX_GRAND_SYMBOL_LEVEL: Int = 11

    // Grand Sacred Symbols (maplestorywiki Grand_Sacred_Symbol:_Tallahart): at level 1 EXP +10%, Meso and item drop +5%;
    // each level adds 4% EXP and 1% Meso and drop
    private const val GRAND_SYMBOL_EXP_BASE: Int = 10
    private const val GRAND_SYMBOL_EXP_PER_LEVEL: Int = 4
    private const val GRAND_SYMBOL_MESO_DROP_BASE: Int = 5
    private const val GRAND_SYMBOL_MESO_DROP_PER_LEVEL: Int = 1
    @JvmStatic
    fun getGrandSymbolExpRate(itemId: Int, level: Int): Int {
        return if (isGrandSymbol(itemId) && level > 0) GRAND_SYMBOL_EXP_BASE + GRAND_SYMBOL_EXP_PER_LEVEL * (level - 1) else 0
    }
    @JvmStatic
    fun getGrandSymbolMesoRate(itemId: Int, level: Int): Int {
        return if (isGrandSymbol(itemId) && level > 0) GRAND_SYMBOL_MESO_DROP_BASE + GRAND_SYMBOL_MESO_DROP_PER_LEVEL * (level - 1) else 0
    }
    @JvmStatic
    fun getGrandSymbolDropRate(itemId: Int, level: Int): Int {
        return getGrandSymbolMesoRate(itemId, level)
    }
    @JvmStatic
    fun getMaxSymbolLevel(itemId: Int): Int {
        if (isArcaneSymbol(itemId)) {
            return MAX_ARCANE_SYMBOL_LEVEL
        }
        return if (isGrandSymbol(itemId)) MAX_GRAND_SYMBOL_LEVEL else MAX_AUTH_SYMBOL_LEVEL
    }

    /** Meso cost of the next symbol level, as the client works it out: required exp x (base + per level x level),
    *  rounded down to 10,000 (Arcane) or 100,000 (Sacred, Grand Sacred). */
    @JvmStatic
    fun getSymbolMoneyReqByLevel(level: Int, itemId: Int): Long {
        val cost: LongArray? = SYMBOL_COST[itemId]
        if (cost != null) {
            val total = getRequiredSymbolExp(level, itemId) * (cost[0] + cost[1] * level)
            val unit: Long = if (isArcaneSymbol(itemId)) 10_000 else 100_000
            return total - total % unit
        }
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getArcaneSymbolMoneyReqByLevel(level, itemId) else getAuthSymbolMoneyReqByLevel(level, itemId)
    }
    @JvmStatic
    fun getSymbolAfByLevel(level: Int, itemId: Int): Long {
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getArcaneSymbolAfByLevel(level).toLong() else getAuthSymbolAfByLevel(level).toLong()
    }
    @JvmStatic
    fun getSymbolStatByLevel(level: Int, itemId: Int): Long {
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getArcaneSymbolStatByLevel(level).toLong() else getAuthSymbolStatByLevel(level).toLong()
    }
    @JvmStatic
    fun getSymbolXenonStatByLevel(level: Int, itemId: Int): Long {
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getArcaneSymbolXenonStatByLevel(level).toLong() else getAuthSymbolXenonStatByLevel(level).toLong()
    }
    @JvmStatic
    fun getSymbolDaHpByLevel(level: Int, itemId: Int): Long {
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getArcaneSymbolDaHpByLevel(level).toLong() else getAuthSymbolDaHpByLevel(level).toLong()
    }

    /** @return the growth from level 1 (no EXP) to the symbol's max level: 2,679 Arcane, 4,565 Sacred */
    @JvmStatic
    fun getSymbolExpToMaxLevel(itemId: Int): Int {
        var total = 0
        for (level in 1 until getMaxSymbolLevel(itemId)) {
            total += getRequiredSymbolExp(level, itemId)
        }
        return total
    }
    @JvmStatic
    fun getRequiredSymbolExp(level: Int, itemId: Int): Int {
        val type = SymbolType.byItemId(itemId)
        return if (type == SymbolType.Arcane) getRequiredArcaneSymbolExp(level) else getRequiredAuthSymbolExp(level)
    }
    @JvmStatic
    fun getArcaneSymbolMoneyReqByLevel(level: Int, itemId: Int): Long {
        if (itemId == 1712001) { /*VJ symbol*/
            return 2370000L + level * 7130000L
        } else {
            return 12440000L + level * 6600000L
        }
    }
    @JvmStatic
    fun getArcaneSymbolAfByLevel(level: Int): Int {
        return 20 + level * 10
    }
    @JvmStatic
    fun getArcaneSymbolStatByLevel(level: Int): Int {
        return 200 + level * 100
    }
    @JvmStatic
    fun getArcaneSymbolXenonStatByLevel(level: Int): Int {
        return 78 + level * 39
    }
    @JvmStatic
    fun getArcaneSymbolDaHpByLevel(level: Int): Int {
        return (5250) + level * 1750
    }
    @JvmStatic
    fun getRequiredAuthSymbolExp(curLevel: Int): Int {
        if (curLevel == 0 || curLevel >= MAX_AUTH_SYMBOL_LEVEL) {
            return 0
        }
        return 9 * curLevel * curLevel + 20 * curLevel
    }
    @JvmStatic
    fun getAuthSymbolMoneyReqByLevel(level: Int, itemId: Int): Long {
        if (itemId == 1713000) { /*Cernium*/
            return 96900000L + level * 88500000L
        } else {
            return 106600000L + level * 97300000L
        }
    }
    @JvmStatic
    fun getAuthSymbolAfByLevel(level: Int): Int {
        return level * 10
    }
    @JvmStatic
    fun getAuthSymbolStatByLevel(level: Int): Int {
        return 300 + level * 200
    }
    @JvmStatic
    fun getAuthSymbolXenonStatByLevel(level: Int): Int {
        return 117 + level * 78
    }
    @JvmStatic
    fun getAuthSymbolDaHpByLevel(level: Int): Int {
        return (5250) + level * 3500
    }
    @JvmStatic
    fun isCashWeapon(itemID: Int): Boolean {
        return getItemPrefix(itemID) == EquipPrefix.CashWeapon.getVal()
    }
    @JvmStatic
    fun isCashEffect(itemID: Int): Boolean {
        return getItemPrefix(itemID) == 501
    }

    /** GMS: weekly (and monthly) bosses drop the weekly crystal, daily ones the daily (INTENSE_POWER_CRYSTAL). */
    const val INTENSE_POWER_CRYSTAL_WEEKLY: Int = 4001928
    @JvmStatic
    fun isIntensePowerCrystal(itemId: Int): Boolean {
        return itemId == INTENSE_POWER_CRYSTAL || itemId == INTENSE_POWER_CRYSTAL_WEEKLY
    }
    @JvmStatic
    fun isPetWear(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 180
    }

    /** Medal of Honor: monsters (level 30+) drop it; picking it up gives Honor EXP for Inner Ability rerolls. */
    const val MEDAL_OF_HONOR: Int = 2431174
    // BOSS_MEDAL_OF_HONOR (2433103, defined above): every boss clear drops one, and the boss loot pools some more
    /** The Medal of Honor some monsters drop as a double-click item (its script is missing): works like the above. */
    const val MEDAL_OF_HONOR_OLD: Int = 2434021
    /** Chance (out of 10000, before the drop rate) that a monster of level 30 or higher drops a Medal of Honor. */
    const val MEDAL_OF_HONOR_DROP_CHANCE: Int = 150
    /** Honor EXP per Medal of Honor (an Inner Ability reroll costs 100 at Rare up to 8,000 at Legendary). */
    const val MEDAL_OF_HONOR_EXP: Int = 100
    const val BOSS_MEDAL_OF_HONOR_EXP: Int = 1000
    /** The Large Boss Medal of Honor dropped by bosses; 5,000 Honor EXP (per its description). */
    const val LARGE_BOSS_MEDAL_OF_HONOR: Int = 2633892
    const val LARGE_BOSS_MEDAL_OF_HONOR_EXP: Int = 5000

    /** Gollux's Head / Left Shoulder / Right Shoulder Teleport Rocks: stack up to this many (the WZ says 1). */
    const val GOLLUX_TELEPORT_ROCK_SLOT_MAX: Int = 100

    /** @return whether this is one of the Gollux Teleport Rocks (2432091-2432093, scripts/item/consume_243209x.py) */
    @JvmStatic
    fun isGolluxTeleportRock(itemId: Int): Boolean {
        return itemId >= 2432091 && itemId <= 2432093
    }

    /** @return the Honor EXP picking up this item gives (0: not a Medal of Honor) */
    @JvmStatic
    fun getHonorExpFromMedal(itemId: Int): Int {
        when (itemId) {
            MEDAL_OF_HONOR, MEDAL_OF_HONOR_OLD -> return MEDAL_OF_HONOR_EXP
            BOSS_MEDAL_OF_HONOR -> return BOSS_MEDAL_OF_HONOR_EXP
            LARGE_BOSS_MEDAL_OF_HONOR -> return LARGE_BOSS_MEDAL_OF_HONOR_EXP
            else -> return 0
        }
    }
    @JvmStatic
    fun isNotRunOnPickup(itemId: Int): Boolean {
        return itemId == BLACK_MAGE_TOKEN || KEPT_ON_PICKUP.get().contains(itemId)
    }

    // runOnPickup items kept as items (resources/data/kept-on-pickup.tsv)
    private val KEPT_ON_PICKUP: Supplier<MutableSet<Int>> = DataTable.cached("kept-on-pickup",
        { t: DataTable ->
            val items: MutableSet<Int> = HashSet()
            for (row: DataTable.Row in t.rows()) {
                items.add(row.i("item"))
            }
            items
        })

    @JvmStatic
    fun isSameBodyPart(itemId1: Int, itemId2: Int): Boolean {
        return getItemPrefix(itemId1) == getItemPrefix(itemId2)
    }
    @JvmStatic
    fun isFauxmiliarCard(itemId: Int): Boolean {
        return itemId == 2871250 || itemId == 2871251
    }
    @JvmStatic
    fun isMysticalFamiliarCard(itemId: Int): Boolean {
        return itemId == MYSTICAL_FAMILIAR_CARD || itemId == MYSTICAL_FAMILIAR_CARD_2
    }
    @JvmStatic
    fun isDemonAegis(itemId: Int): Boolean {
        return itemId / 1000 == 1099
    }
    @JvmStatic
    fun isMPPotion(itemId: Int): Boolean {
        val ii = ItemData.getItemInfoByID(itemId)
        if (ii == null || ii.getSpecStats() == null || ii.getSpecStats().size == 0) {
            return false
        }
        return ii.getSpecStats().containsKey(SpecStat.mp) || ii.getSpecStats().containsKey(SpecStat.mpR)
    }
    @JvmStatic
    fun isHPPotion(itemId: Int): Boolean {
        val ii = ItemData.getItemInfoByID(itemId)
        if (ii == null || ii.getSpecStats() == null || ii.getSpecStats().size == 0) {
            return false
        }
        return ii.getSpecStats().containsKey(SpecStat.hp) || ii.getSpecStats().containsKey(SpecStat.hpR)
    }
    @JvmStatic
    fun isBagItem(itemId: Int): Boolean {
        return isEtcBagItem(itemId) || isUseBagItem(itemId) || isInstallBagItem(itemId)
    }
    @JvmStatic
    fun isEtcBagItem(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 433
    }
    @JvmStatic
    fun isUseBagItem(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 265
    }
    @JvmStatic
    fun isInstallBagItem(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 308
    }
    @JvmStatic
    fun isCoinItem(itemId: Int): Boolean {
        return getItemPrefix(itemId) == 431 || itemId == 4001254 || itemId == 4001620 || itemId == 4001623
    }
    @JvmStatic
    fun isStackable(item: Item): Boolean {
        val invType = item.getInvType()
        return invType.isStackable(item.getItemId()) && !item.hasExpireDate()
    }
    @JvmStatic
    fun isJewel(itemId: Int): Boolean {
        return itemId / 10 == 135297
    }
    @JvmStatic
    fun isBallast(itemId: Int): Boolean {
        return itemId / 10 == 135293
    }
    @JvmStatic
    fun isFace(itemId: Int): Boolean {
        return LookIds.isFace(itemId)
    }
    @JvmStatic
    fun isHair(itemId: Int): Boolean {
        return LookIds.isHair(itemId)
    }

    /** The skins of Character.wz (000020xx.img: skin xx). */
    private val SKINS: MutableSet<Int> = mutableSetOf(
        0, 1, 2, 3, 4, 5, 9, 10, 11, 12, 13, 15, 16, 18, 19, 20, 21, 22,
                    23, 24, 25, 26, 27, 28, 29, 30, 32, 33, 34, 35, 36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52
    )

    /** @return the skins of Character.wz, lowest first */
    @JvmStatic
    fun getSkins(): MutableList<Int> {
        return SKINS.sorted().toMutableList()
    }
    @JvmStatic
    fun isSkin(opt: Int): Boolean {
        return SKINS.contains(opt)
    }
    @JvmStatic
    fun isCash(id: Int): Boolean {
        if (isEquip(id)) {
            val equipInfo = ItemData.getEquipInfoById(id)
            return equipInfo != null && equipInfo.isCash()
        } else {
            val itemInfo = ItemData.getItemInfoByID(id)
            return itemInfo != null && itemInfo.isCash()
        }
    }
    @JvmStatic
    fun canWearShield(weaponType: WeaponType): Boolean {
        return weaponType == WeaponType.OneHandedAxe
            || weaponType == WeaponType.OneHandedMace
            || weaponType == WeaponType.OneHandedSword
            || weaponType == WeaponType.Dagger
            || weaponType == WeaponType.Claw /*a Night Lord's Dragon Khanjar; the client allows it. From knightranger (MR !19)*/
            || weaponType == WeaponType.Wand
            || weaponType == WeaponType.Staff
            || weaponType == WeaponType.None
            || weaponType == WeaponType.Desperado

    }
    @JvmStatic
    fun getCharmExpByItemId(itemId: Int): Int {
        val prefix = getItemPrefix(itemId)
        val eqpPrefix = EquipPrefix.getByVal(prefix)
        if (eqpPrefix == null) {
            return 0
        }
        when (eqpPrefix) {
            EquipPrefix.Hat -> return 50
            EquipPrefix.Overall, EquipPrefix.CashWeapon -> return 60
            EquipPrefix.FaceAccessory, EquipPrefix.EyeAccessory, EquipPrefix.Earrings,
            EquipPrefix.Shoes, EquipPrefix.Gloves -> return 40
            EquipPrefix.Shield -> return 10
            EquipPrefix.Top, EquipPrefix.Bottom, EquipPrefix.Cape -> return 30
            else -> return 0
        }
    }

    @JvmStatic
    fun isOzPill(itemId: Int): Boolean {
        return OzConstants.PILLS.containsKey(itemId)
    }
    @JvmStatic
    fun isOzRing(itemId: Int): Boolean {
        when (itemId) {
            1113098, 1113099, 1113100, 1113101, 1113102, 1113103, 1113104, 1113105, 1113106, 1113107,
            1113108, 1113109, 1113110, 1113111, 1113112, 1113113, 1113114, 1113115, 1113116, 1113117,
            1113118, 1113119, 1113120, 1113121, 1113122, 1113123, 1113124, 1113125, 1113126, 1113127,
            1113128 -> return true
        }
        return false
    }
    @JvmStatic
    fun isLotteryItem(itemId: Int): Boolean {
        return LotteryItemConstants.getRewardPoolFromLotteryItem(itemId).size > 0
    }

    /**
    * Check if item has a random level upon equip creation (such as Oz Rings)
    *
    * @param itemId
    * @return
     */
    @JvmStatic
    fun isRandomLevelUponEquipCreationItem(itemId: Int): Boolean {
        return isOzRing(itemId)
    }

    /**
    * The level a ring comes at (Character.wz info/level/defaultSlotLevel), 0 when the data gives none and the ring
    * rolls one instead. The Challenger special skill rings are given at level 4, not rolled.
    *
    * @param itemId
    * @return
     */
    @JvmStatic
    fun getDefaultSlotLevel(itemId: Int): Int {
        when (itemId) {
            1113344, 1113345, 1113346, 1113347, 1113348, 1113349, 1113355, 1113356 -> return 4
            else -> return 0
        }
    }

    /**
    * Used for items that have a set random level upon creation (such as Oz Rings)
    *
    * @param itemId
    * @return
     */
    @JvmStatic
    fun getRandomLevelByItemId(itemId: Int): Int {
        if (!isRandomLevelUponEquipCreationItem(itemId)) {
            return 0
        }

        when (itemId) {
            1113098 -> { // Ring of Restraint
                val di = Util.getRandomDropInfoByChance(mutableSetOf(
                        DropInfo(1, 500), // equip level 1
                        DropInfo(2, 350), // equip level 2
                        DropInfo(3, 150), // equip level 3
                        DropInfo(4, 10) // equip level 4
                ))
                return if (di == null) 1 else di.getItemID()
            }
            // Durability Ring, Critical Damage Ring, Weapon Jump S/D/I/L Ring, Risk Taker Ring, Crisis HM Ring
            1113103, 1113104, 1113113, 1113114, 1113115, 1113116, 1113122, 1113125 -> {
                val di = Util.getRandomDropInfoByChance(mutableSetOf(
                        DropInfo(1, 490), // equip level 1
                        DropInfo(2, 300), // equip level 2
                        DropInfo(3, 170), // equip level 3
                        DropInfo(4, 40) // equip level 4
                ))
                return if (di == null) 1 else di.getItemID()
            }
            else -> { // every other Oz Ring
                val di = Util.getRandomDropInfoByChance(mutableSetOf(
                        DropInfo(1, 450), // equip level 1
                        DropInfo(2, 250), // equip level 2
                        DropInfo(3, 200), // equip level 3
                        DropInfo(4, 100) // equip level 4
                ))
                return if (di == null) 1 else di.getItemID()
            }
        }
    }

    @JvmStatic
    fun isNotLootableByPetVac(drop: Drop): Boolean {
        if (drop.isMoney()) {
            return false
        }

        return drop.isByPickPocket()
    }
}
