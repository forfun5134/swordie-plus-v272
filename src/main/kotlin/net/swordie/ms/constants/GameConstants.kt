package net.swordie.ms.constants

import net.swordie.ms.ServerConstants
import net.swordie.ms.ServerSettings
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.connection.ClientText
import net.swordie.ms.connection.packet.QuickMoveInfo
import net.swordie.ms.enums.BaseStat
import net.swordie.ms.enums.CharPotGrade
import net.swordie.ms.enums.EnchantStat
import net.swordie.ms.enums.InvType
import net.swordie.ms.enums.ItemGrade
import net.swordie.ms.enums.ItemJob
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.util.Rect
import net.swordie.ms.util.Util
import java.util.Collections
import java.util.function.Supplier

/**
 * Created on 1/23/2018.
 */
object GameConstants {
    const val CONNECTION_IDLE_SECONDS: Int = 300

    const val CONNECTION_IDLE_SECONDS_MAX: Int = 3600

    const val ARCHELLE_NPC: Int = 1540945

    const val COLLECTOR_NPC: Int = 9001212

    // ---- Quality of life settings (set to false / 1 to get the original behaviour back) ----
    // Equips get their hidden potential and bonus potential revealed as soon as they're obtained (picked up, quest
    // rewards, crafting, shops, ...) or a potential scroll is used on them, so no Magnifying Glass is needed.

    /**
     * Every scroll succeeds: equip scrolls (normal, chaos, clean slate, innocence, white), spell traces, potential and
     * bonus potential scrolls, potential/bonus potential stamps, soul enchanters, golden hammers and mastery books.
     * Cursed scrolls never destroy items and no upgrade slots are lost. Only the default of the setting
     * scrolls_always_succeed (ServerFeatures); Star Force has its own (star_force_always_succeeds).
     */
    const val SCROLLS_ALWAYS_SUCCEED: Boolean = true

    /**
     * @param settings the game settings of the world the scroll is used in
     * @return whether a scroll with the given success chance (in %) succeeds
     */
    @JvmStatic
    fun rollScrollSuccess(chance: Int, settings: FeatureValues): Boolean {
        return settings.on(ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED)
                || Util.succeedProp(boosted(chance, settings))
    }

    /** @return the world's luck_boost setting as a multiplier (2.0 = double the official odds, never below 1) */
    @JvmStatic
    fun luckBoost(settings: FeatureValues): Double {
        return Math.max(100, settings.getInt(ServerFeatures.Feature.LUCK_BOOST)) / 100.0
    }

    /** @return a chance in % with the world's luck_boost applied, capped at 100 */
    @JvmStatic
    fun boosted(chance: Int, settings: FeatureValues): Int {
        return boosted(chance, 100, settings)
    }

    /** @return a chance out of outOf with the world's luck_boost applied, capped at outOf */
    @JvmStatic
    fun boosted(chance: Int, outOf: Int, settings: FeatureValues): Int {
        if (chance <= 0) {
            return chance
        }
        return Math.min(outOf, Math.round(chance * luckBoost(settings)).toInt())
    }

    /**
     * Odds of ordered outcomes (worst first) with the world's luck_boost applied: every outcome better than the most
     * common one gets its odds multiplied (best first, capped by what is left), paid for by the worst outcomes. Same
     * total.
     */
    @JvmStatic
    fun boostedOdds(odds: IntArray, settings: FeatureValues): IntArray {
        var boost: Double = luckBoost(settings)
        var res: IntArray = odds.clone()
        if (boost <= 1 || odds.size < 2) {
            return res
        }
        var mode: Int = 0
        for (i in 1 until odds.size) {
            if (odds[i] > odds[mode]) {
                mode = i
            }
        }
        var left: Int = 0 // what the most common and worse outcomes can give up
        for (i in 0..mode) {
            left += odds[i]
        }
        var extra: Int = 0
        for (i in odds.size - 1 downTo mode) {
            var add: Int = Math.min(Math.round(odds[i] * (boost - 1)).toInt(), Math.max(0, left))
            res[i] += add
            left -= add
            extra += add
        }
        var iTake = 0
        while (iTake <= mode && extra > 0) { // paid by the worst outcomes, the most common last
            val take = Math.min(res[iTake], extra)
            res[iTake] -= take
            extra -= take
            iTake++
        }
        return res
    }

    // Drops of a killed mob go straight into the inventories of the killer and their party members on the map (each
    // drop to someone allowed to pick it up), solo or in a party. Bosses: AUTO_LOOT_BOSS_DROPS.

    const val AUTO_LOOT: Boolean = true

    // Monsters only drop equips the killer (or a party member on the map) can use: right class, a weapon or secondary
    // weapon their skills work with, and the right gender. Level requirements are not checked.

    const val EQUIP_DROPS_FOR_KILLER_ONLY: Boolean = true

    // Instead of a pickup message per looted equip, one summary ("3 Unique Equips, 5 Equips Obtained.") once nothing
    // has been looted for EQUIP_LOOT_SUMMARY_DELAY_SECONDS.

    const val SUMMARIZE_EQUIP_LOOT: Boolean = false

    const val EQUIP_LOOT_SUMMARY_DELAY_SECONDS: Int = 5

    // Monsters don't drop the generic equipment scrolls ("Scroll for Earring for DEX 100%", "Dark Scroll for ...",
    // "Tablet for ..."); special scrolls (chaos, clean slate, potential, event scrolls, ...) still drop.

    const val NO_GENERIC_SCROLL_DROPS: Boolean = true

    /** Swordie Plus: monsters never drop crafting recipes (or the boxes that give random ones). */
    const val NO_RECIPE_DROPS: Boolean = false

    // @enhance (Scroll & Star Force) charges extra for the convenience, in %: Spell Traces +10%, mesos +100%

    const val AUTO_ENHANCE_TRACE_MARKUP_PERCENT: Int = 10

    const val AUTO_ENHANCE_MESO_MARKUP_PERCENT: Int = 100

    /** Bots keep the old @enhance meso markup (and pay no @optimize markup or fee). */
    const val AUTO_ENHANCE_BOT_MESO_MARKUP_PERCENT: Int = 10

    /** @optimize's meso markup on Star Force, flames and cube fees, in % (300 = 4x the by-hand price). */
    const val OPTIMIZE_MESO_MARKUP_PERCENT: Int = 300

    /** @optimize's convenience fee per run, in % of the mesos carried when the run starts. */
    const val OPTIMIZE_CONVENIENCE_FEE_PERCENT: Int = 2

    // Boss equip drop odds, per equip, counting the drop rate (the odds a player actually gets):
    // below BOSS_EQUIP_LOW_ODDS_BELOW % -> BOSS_EQUIP_LOW_ODDS %; below BOSS_EQUIP_MID_ODDS_BELOW % -> BOSS_EQUIP_MID_ODDS %;
    // higher odds get BOSS_EQUIP_DROP_BONUS_PERCENT % more (30 = 1.3x; never past 100%). 0 bonus = all off.

    const val BOSS_EQUIP_DROP_BONUS_PERCENT: Int = 30

    const val BOSS_EQUIP_LOW_ODDS_BELOW: Double = 10.0

    const val BOSS_EQUIP_LOW_ODDS: Double = 15.0

    const val BOSS_EQUIP_MID_ODDS_BELOW: Double = 20.0

    const val BOSS_EQUIP_MID_ODDS: Double = 25.0

    // The boss window's teleport works for every boss without its prerequisite quest line (the client is told those
    // quests are done; nothing is saved). Quests already in progress keep their real state.

    const val BOSS_UI_IGNORE_QUEST_REQUIREMENTS: Boolean = true

    // @enhance: true = scrolling and Star Forcing with the command is free; false = the usual Spell Traces and mesos

    const val AUTO_ENHANCE_FREE: Boolean = false

    // Boss loot goes straight into the inventories of the players who fought the boss (dealt out in turns among the
    // ones allowed to pick each drop up); what doesn't fit stays on the ground.

    const val AUTO_LOOT_BOSS_DROPS: Boolean = true

    // The first @job choice (as a beginner) puts STR/DEX/INT/LUK back to 4 and returns the rest as AP, so the points a
    // beginner put into STR automatically can go into the new class's stats.

    const val JOB_PATH_REFUND_ABILITY_POINTS: Boolean = true

    // @pet: price in mesos of a pet with every pet skill, of unlocking every skill on an owned pet, and of the pet
    // shop's items

    const val PET_PACKAGE_PRICE: Long = 250_000_000L

    const val PET_SET_PRICE: Long = 500_000_000L // pets of a 3-pet set (set skill)

    const val PET_WONDER_PRICE: Long = 1_000_000_000L // Wonder pets (stronger set skill)

    const val PET_LUNA_PRICE: Long = 3_000_000_000L // Luna pets (strongest set skill, wider pickup)

    const val PET_SKILL_UNLOCK_PRICE: Long = 100_000_000L

    const val PET_FOOD_PRICE: Long = 10_000L

    const val PET_SNACK_PRICE: Long = 50_000L

    const val ROCK_OF_EVOLUTION_PRICE: Long = 5_000_000L

    // Spell Traces stack up to this many per slot; 0 = the game data's (Item.wz slotMax, 90,000 in v272 like GMS).
    // A v272 stack is a 4-byte count, so any value works, but the client merges stacks up to its own Item.wz slotMax.

    const val SPELL_TRACE_SLOT_MAX: Int = 0

    // Charm EXP from items is multiplied by this (6 = +500%): equipping an item, using an item with charm EXP, and
    // getting a title (Set-up item) with charm EXP (once per title)

    const val CHARM_EXP_MULTIPLIER: Int = 1

    // Quest-only items only drop (are visible) for players who still need more of them for a quest in progress.

    const val QUEST_DROPS_ONLY_WHILE_NEEDED: Boolean = true

    // Warn players about items that expire before the next expiry check (see EXPIRY_TIME_CHECK).

    const val EXPIRY_WARNINGS: Boolean = true

    // Tell players when a quest's last mob/item/meso requirement is done and to whom to turn it in.

    const val QUEST_READY_NOTICE: Boolean = false

    // Developer messages ("Starting script ...", "[Info] Accepted quest ...", "(Field) Not coded ...") are never shown
    // to players unless this is true; Tester/GM accounts see them only while debug mode is on (!debug).

    const val SHOW_DEBUG_MESSAGES_TO_PLAYERS: Boolean = false

    // Multiplies the max stack size of Use/Set-up/Etc items. Keep at 1 unless the client's Item.wz slotMax values
    // are raised too: the client uses its own slotMax when moving/merging items.

    const val SLOT_MAX_MULTIPLIER: Int = 1

    // ---- EXP curve (MobExpConstants) ----
    // Below level 10 the "EXP rate (levels 1-9)" applies and from 10 the server's EXP rate (server_rates table).
    // From CUSTOM_EXP_FROM_LEVEL a gentler EXP-to-level curve is used (CUSTOM_EXP_TO_LEVEL[level - 200]): the time per
    // level grows slowly (~(level - 200)^1.6) instead of jumping at 200/210/220/.../250 like the official table, and is
    // never slower than the official table. The client's EXP bar uses the official table, so instead of lowering the
    // EXP needed, monster EXP is multiplied by officialExp / customExp: the bar fills at the curve's pace.
    // Passive skills of every class from a character's earlier lives keep counting after a rebirth (they stack), as
    // the client counts them.

    const val REBIRTH_PASSIVES_STACK: Boolean = true

    const val CUSTOM_EXP_CURVE: Boolean = true

    // each level of the curve from CUSTOM_EXP_FROM_LEVEL takes this share of its time (0.6 = 40% less)

    const val CUSTOM_EXP_TIME_FACTOR: Double = 0.6

    const val CUSTOM_EXP_FROM_LEVEL: Int = 200

    @JvmField
    val CUSTOM_EXP_TO_LEVEL: LongArray = longArrayOf(        2207026000L, 2272259000L, 2372701000L, 2464643000L, // 200-203
            2577243000L, 2953298000L, 4356279000L, 4879032000L, // 204-207
            5464516000L, 6120258000L, 6877837000L, 7582458000L, // 208-211
            8327855000L, 13392408000L, 14865573000L, 19325244000L, // 212-215
            21064516000L, 22543497000L, 23787729000L, 25074151000L, // 216-219
            29255425000L, 31821121000L, 34896810000L, 37360653000L, // 220-223
            39172286000L, 41937437000L, 45699645000L, 48679738000L, // 224-227
            51372624000L, 63600000000L, 66300450000L, 69055459000L, // 228-231
            71864317000L, 74726345000L, 77640890000L, 82564903000L, // 232-235
            88826779000L, 94649757000L, 98054594000L, 103154606000L, // 236-239
            108650319000L, 114342394000L, 120234610000L, 128067942000L, // 240-243
            132181344000L, 138707539000L, 145164519000L, 154671578000L, // 244-247
            159301683000L, 166708381000L, 174345809000L, 182224045000L, // 248-251
            190340820000L, 201170805000L, 214039881000L, 223206497000L, // 252-255
            238014937000L, 247875570000L, 258028687000L, 268448328000L, // 256-259
            279646781000L, 290667169000L, 297662790000L, 315807031000L, // 260-263
            362906757000L, 616046632000L, 636112501000L, 882771612000L, // 264-267
            929411589000L, 1068475346000L, 1130086713000L, 1178408198000L, // 268-271
            1258596672000L, 1284770983000L, 1373372898000L, 1410359903000L, // 272-275
            1438634103000L, 1467132409000L, 1495853651000L, 1524796681000L, // 276-279
            1553960373000L, 1583343620000L, 1612945331000L, 1642764439000L, // 280-283
            1672799892000L, 1703050655000L, 1733515711000L, 1764194061000L, // 284-287
            1795084721000L, 1826186721000L, 1857499110000L, 1889020948000L, // 288-291
            1920751312000L, 1952689292000L, 1984833992000L, 2017184531000L, // 292-295
            2049740038000L, 2082499656000L, 2115462542000L, 2148627864000L, // 296-299
        )

    // Cooldown of @go (the travel in @menu doesn't use it, like the old @qm).

    const val TRAVEL_COMMAND_COOLDOWN_SECONDS: Int = 60

    // Custom quest records (not in Quest.wz) used to remember things across logins.

    const val FREE_MARKET_RETURN_QR: Int = 89999950 // map to return to when leaving the Free Market

    const val VISITED_TOWNS_QR: Int = 89999951 // towns visited, for @go

    const val HOME_QR: Int = 89999941 // server-only record: Home dailies and cooldowns (caretaker support, crystal ball)

    const val MENU_RECENT_QR: Int = 89999948 // server-only record: the last places @menu took the character

    // ---- Rebirth (@rebirth / the NPC Lawry, see RebirthModule) ----

    const val REBIRTH_MIN_LEVEL: Int = 255

    const val REBIRTH_MAX_COUNT: Int = 0 // 0 = unlimited

    const val REBIRTH_BONUS_AP: Int = 5 // extra AP per rebirth done, given at each rebirth (5, 10, 15, ...)

    const val REBIRTH_RESET_STATS: Boolean = false // true: STR/DEX/INT/LUK, max HP/MP and AP go back to a new character's

    // gift box delivery on a character's first rebirth: level 1 equipment any class can wear

    @JvmField
    val FIRST_REBIRTH_GIFT: IntArray = intArrayOf(        1302067, // Maple 1500 Anniv. Flag (one-handed sword, all stats +1, attack 38)
            1042167, // Simple Warrior Top (unisex, no job requirement)
            1062115, // Simple Warrior Pants
            1072445, // New Member Shoes (speed +40, jump +30)
            1102585, // Maple Cape (Level 1)
        )

    const val REBIRTH_QR: Int = 89999952 // server-only record: rebirth count and old job path

    const val JOB_PATH_MIN_LEVEL: Int = 10 // @job: level from which a beginner can choose any job path

    const val JOB_PATH_QR: Int = 89999953 // server-only record: the job path chosen with @job

    // Shown wherever @job is offered: choosing a path skips the class's official questline

    const val JOB_PATH_WARNING: String = "Choosing a job path with @job advances you automatically, so you " +
            "won't experience your class's job advancement questline and story as intended on the official servers."

    const val CHARM_ITEMS_QR: Int = 89999954 // server-only record: titles that already gave their charm EXP

    const val CHARM_ITEMS_QR_EXTRA_FIRST: Int = 89999960 // ...continued in 89999960-89999979 when it gets long

    const val CHARM_ITEMS_QR_EXTRA_COUNT: Int = 20

    const val HIDDEN_RECORD_MAX_LENGTH: Int = 250 // quest records are stored in a varchar(255)

    const val CHANNELS_PER_WORLD: Int = 3

    const val BUFFED_CHANNELS: Int = CHANNELS_PER_WORLD

    const val TRANSMOG_FROM_STORAGE: Boolean = true // @transmog can also copy looks from items in storage

    // Map.wz info/ReviveCurFieldOfNoTransferNotDamaged: 2000 on every one of the 576 maps that set it

    const val REVIVE_IN_PLACE_INVINCIBLE_MS: Int = 2000

    const val RESET_COOLDOWNS_AFTER_BOSS: Boolean = false // leaving a boss encounter ends all skill cooldowns

    // Boss cooldowns (BossCooldown) are off: any boss can be entered again right away, and nothing about them is
    // tracked or saved (no work or database writes on boss entry or clear). BossCooldown's hours only count when true.

    const val BOSS_COOLDOWNS: Boolean = false

    // "[First Clear] <name> defeated <boss> (<difficulty>) for the first time!" to the whole world (BossFirstClearModule)

    const val BOSS_FIRST_CLEAR_ANNOUNCE: Boolean = false

    const val NO_DROPS_FOR_MAXED_ARCANE_SYMBOLS: Boolean = false // a maxed Arcane Symbol stops dropping for that player

    // an Arcane or Sacred Symbol obtained from any source merges into the same equipped symbol, which then levels up as
    // far as growth and mesos allow; a copy of a max level equipped symbol turns to dust (SymbolAutoMergeModule)

    const val AUTO_MERGE_SYMBOLS: Boolean = false

    // Arcane River story skip (Spiegelmann, ArcaneRiverSkipModule): server-only record of the levels the skip prompt
    // was already offered at, and how long the prompt (and its protection) may stay open

    const val ARCANE_SKIP_PROMPT_QR: Int = 89999959

    const val ARCANE_SKIP_PROMPT_SECONDS: Int = 60

    // New-player help (OnboardingModule): a welcome on a character's first login, a welcome box on its first town visit
    // (characters up to ONBOARDING_WELCOME_BOX_MAX_LEVEL only) and one tip at a few level milestones. The new player
    // guide (@menu > Help) is always there.

    const val ONBOARDING_TIPS: Boolean = true

    const val ONBOARDING_QR: Int = 89999980 // server-only record: which welcome messages/tips were shown

    const val ONBOARDING_WELCOME_BOX_MAX_LEVEL: Int = 30

    const val FIRST_JOB_SP_QR: Int = 89999990 // server-only record: the 1st job SP check of a job path character is done

    const val TEST_KIT_QR: Int = 89999972 // server-only record: the job TestCharacterKit gives at the next login

    // the server's day and weekend (buffed channels, rested EXP)

    const val CASH_SHOP_PREFER_PREPAID: Boolean = true // NX purchases spend NX Prepaid first, whichever NX type is selected

    // the EXP, drop, meso and NX rates are in ServerRates (the server_rates table)

    /**
     * The most mesos a character holds, as in GMS: 1 below ten trillion. Storage and trades use the same cap.
     * The v271.5 client's own limit (0x1409491B3 returns 0x9184E729FFF). Contributed by irohn (from GitLab).
     */
    const val MAX_MONEY: Long = 9_999_999_999_999L

    /** GMS keeps Fame between -99,999 and 99,999. */
    const val MAX_FAME: Int = 99_999

    const val MIN_FAME: Int = -99_999

    /** @return fame held between {@link #MIN_FAME} and {@link #MAX_FAME} */
    @JvmStatic
    fun capFame(fame: Long): Int {
        return Math.max(MIN_FAME, Math.min(MAX_FAME, fame.toInt()))
    }

    const val DAMAGE_SKIN_MAX_SIZE: Short = 100

    const val MAX_PET_AMOUNT: Int = 3

    const val MAX_HP_MP: Int = 500000

    /** Max HP or Max MP one ability point adds. */
    const val HP_MP_PER_AP: Int = 20

    const val DAMAGE_CAP: Long = 10_000_000_000_000L

    const val BEGINNER_SP_MAX_LV: Int = 7

    const val RESISTANCE_SP_MAX_LV: Int = 10

    const val QUICKSLOT_LENGTH: Int = 32

    const val MAX_TRUNK_SIZE: Int = 128

    const val DEFAULT_TRUNK_SIZE: Int = 20 // a new account's storage with no extra storage slots

    const val MAX_CHAT_MESSAGE_LENGTH: Int = 70

    // the v265 client reads the rest of a remote attack / skill prepare while the action is below its action count
    // (over 3100, loaded at start; HEXA and newer class actions are past 2386): send it for any real action

    const val MAX_ATTACK_ACTION: Short = Short.MAX_VALUE

    const val FIELD_REMOVAL_TIME: Int = 30

    const val PIC_ON_V_MATRIX_OPEN: Boolean = false // if true,  PIC will be required when opening VMatrix UI

    const val EXPIRY_TIME_CHECK: Long = 15 // minutes

    // User Death

    const val BUFF_FREEZER_TIMER: Int = 30 // 30 seconds

    const val USER_REVIVE_TIMER: Int = 5 // 5 seconds

    const val DEATH_PENALTY_MAX_DURATION: Int = 10 * 60 // GMS v271: 585 s with a 2.5% reduction

    const val DEATH_PENALTY_DROP_DEBUFF: Int = 80 // 80% less drop rate

    const val DEATH_PENALTY_EXP_DEBUFF: Int = 80 // 80% less exp

    // Stats

    const val HP_PER_LEVEL: Int = 50

    const val MP_PER_LEVEL: Int = 37

    const val STR_HP_MULT: Double = 1.5

    const val STR_MP_MULT: Double = 0.75

    const val INT_HP_MULT: Double = 0.75

    const val INT_MP_MULT: Double = 1.5

    const val LETHE_HP_PER_LEVEL: Int = 20

    const val LETHE_MP_PER_LEVEL: Int = 39

    // Field

    const val NO_MAP_ID: Int = 999999999

    const val HYPER_ROCK_SLOTS: Int = 13

    const val VIDEO_FIELD: Int = 931050990 // Used for Effects and/or Videos

    const val ARDENTMILL: Int = 910001000

    const val GUILD_BASE: Int = 200000301

    const val FOREST_OF_TENACITY: Int = 993001000

    const val DEFAULT_FIELD_MOB_CAPACITY: Int = 25

    /** Default of the setting mob_spawn_rate: multiplies every map's Map.wz mobRate (how many monsters the map holds for its size). */
    const val MOB_SPAWN_RATE_MULTIPLIER: Double = 1.75

    /** Default of the setting mob_capacity_max: the most monsters a map holds for one player; it grows up to twice that with more players (official: 40). */
    const val MAX_FIELD_MOB_CAPACITY: Int = 60

    /** With this many players in a map it holds its most monsters (twice its one-player amount, at most MAX_FIELD_MOB_CAPACITY_BUSY). */
    const val FIELD_MOB_CAPACITY_FULL_USERS: Int = 5

    /** Default of the setting mob_capacity_max_busy: the most monsters a map holds however many players are in it (fewer monsters = fewer effects on screen, less client lag). */
    const val MAX_FIELD_MOB_CAPACITY_BUSY: Int = 90

    const val PERCENT: Int = 100

    /** Monsters per square pixel of a map's size (foothold bounds) at a mobRate of 1. */
    const val MOB_CAPACITY_PER_AREA: Double = 0.0000078125

    /** A busy map holds at most this many times its one-player amount. */
    const val MOB_CAPACITY_BUSY_FACTOR: Int = 2

    /** Server-only record: 1 when the character hides other players' attacks and skill effects (@effects). */
    const val HIDE_OTHER_EFFECTS_QR: Int = 89999955

    /** Server-only record: the character's last measured boss fights for @bosses (see BossReadinessModule). */
    const val BOSS_DPS_QR: Int = 89999956

    const val PARTY_QUEST_QR: Int = 89999958 // server-only record: party quest entries per day, clears, rewards

    const val CLAIM_REPORTS_QR: Int = 89999947 // server-only record: player reports made today (date,count)

    const val CHAT_EMOTICON_GROUPS_QR: Int = 89999942 // server-only record: chat emoticon groups in tab order

    const val BUDDY_CAPACITY_QR: Int = 89999992 // server-only record: buddy list size, unset = BUDDY_CAPACITY_DEFAULT

    const val BUDDY_CAPACITY_DEFAULT: Int = 20

    const val BUDDY_CAPACITY_MAX: Int = 200

    const val BUDDY_CAPACITY_STEP: Int = 5 // slots per expansion, as the client's dialog says

    const val BUDDY_CAPACITY_CHEAP_BELOW: Int = 100 // below this size an expansion costs the cheap price

    const val BUDDY_CAPACITY_COST_CHEAP: Long = 50_000

    const val BUDDY_CAPACITY_COST: Long = 1_000_000

    /** Auto-looted drops go straight to the inventory without being shown on the ground (less client lag). */
    const val SILENT_AUTO_LOOT: Boolean = true

    const val BASE_MOB_RESPAWN_RATE: Int = 5000 // In milliseconds

    @JvmField
    val MOB_CHECK_RECT: Rect = Rect(-100, -100, 100, 100)

    const val MIN_LEVEL_FOR_RANDOM_FIELD_OCCURRENCES: Int = 10

    // Drop

    const val DROP_HEIGHT: Int = 100

    const val DROP_DIFF: Int = 20

    const val DROP_DIFF_FROM_FIELD_BORDER: Int = 25

    const val DROP_REMAIN_ON_GROUND_TIME: Int = 120 // 2 minutes

    const val DROP_REMOVE_OWNERSHIP_TIME: Int = 30 // 30 sec

    const val MIN_MONEY_MULT: Int = 20

    const val MAX_MONEY_MULT: Int = 40

    /** The top of a meso drop range: {@code base} times {@link #MAX_MONEY_MULT}, held at the int the drop stores. */
    @JvmStatic
    fun maxMesoDrop(base: Int): Int {
        return Math.min(Int.MAX_VALUE.toLong(), MAX_MONEY_MULT.toLong() * base).toInt()
    }

    const val MAX_DROP_CHANCE: Int = 10000

    // Combo Kill

    const val COMBO_KILL_RESET_TIMER: Int = 10000 // 7 sec

    const val COMBO_KILL_REWARD_BLUE: Int = 50 // Combo kills

    const val COMBO_KILL_REWARD_PURPLE: Int = 350 // Combo kills

    const val COMBO_KILL_REWARD_RED: Int = 750 // Combo kills

    const val COMBO_KILL_REWARD_GOLD: Int = 2000 // Combo kills

    // Multi Kill

    const val MULTI_KILL_BONUS_EXP_MULTIPLIER: Float = 0.01f // Multi Kill Bonus Exp given  =  mobEXP * (( multi Kill Amount - 2 ) * 5) * BONUS_EXP_FOR_MULTI_KILL

    // Aggressive Ranking

    const val AGGRESSIVE_RANKING_UPDATE_DELAY: Long = 1000L // 1000 ms

    // Inner Ability

    const val CHAR_POT_BASE_ID: Int = 70000000

    const val CHAR_POT_END_ID: Int = 70000062

    const val CHAR_POT_RESET_COST: Int = 1

    const val CHAR_POT_GRADE_LOCK_COST_EPIC: Int = 1 // added cost to lock Epic Grade

    const val CHAR_POT_GRADE_LOCK_COST_UNIQUE: Int = 1 // added cost to lock Unique Grade

    const val CHAR_POT_GRADE_LOCK_COST_LEGENDARY: Int = 1 // added cost to lock Legendary Grade

    const val CHAR_POT_LOCK_1_COST: Int = 1

    const val CHAR_POT_LOCK_2_COST: Int = 1

    // Potential on dropped equips, out of 10,000 (GMS-like estimate): none, Rare, Epic, Unique, Legendary;
    // luck_boost raises the chance of a potential and of each rank above Rare

    @JvmField
    val DROP_POTENTIAL_ODDS: IntArray = intArrayOf(7500, 2000, 400, 90, 10)

    /** @return the hidden grade a dropped equip's potential gets in the world of these settings, or None */
    @JvmStatic
    fun rollDropPotentialGrade(settings: FeatureValues): ItemGrade {
        var odds: IntArray = boostedOdds(DROP_POTENTIAL_ODDS, settings)
        var roll: Int = java.util.concurrent.ThreadLocalRandom.current().nextInt(10000)
        val grades = arrayOf(ItemGrade.None, ItemGrade.HiddenRare, ItemGrade.HiddenEpic, ItemGrade.HiddenUnique,
                ItemGrade.HiddenLegendary)
        for (i in 0 until odds.size) {
            if (roll < odds[i]) {
                return grades[i]
            }
            roll -= odds[i]
        }
        return ItemGrade.None
    }

    // BagItem
    // bags per tab, as the client checks a bag index

    const val BAG_ITEM_MAX_CONSUME: Int = 8

    const val BAG_ITEM_MAX_INSTALL: Int = 20

    const val BAG_ITEM_MAX_ETC: Int = 24

    @JvmStatic
    fun getMaxItemPerBagByType(type: InvType): Int {
        return when (type) {
                InvType.CONSUME -> BAG_ITEM_MAX_CONSUME
                InvType.INSTALL -> BAG_ITEM_MAX_INSTALL
                InvType.ETC -> BAG_ITEM_MAX_ETC
                else -> 0
        }
    }

    // Random Portal

    const val RANDOM_PORTAL_NEXT_SPAWN_TIME_QUEST_ID: Int = 89999997 // nextTime=X

    const val RANDOM_PORTAL_SPAWN_CHANCE: Int = 25 // out of a 10,000 (0.25%)

    const val RANDOM_PORTAL_COOLTIME: Int = 30 * 60 * 1000 // 30 minutes

    const val RANDOM_PORTAL_DURATION: Int = 3 * 60 * 1000 // 3 minutes

    const val INFERNO_WOLF_HP: Long = 60_000_000_000_000L // 60 tril

    const val LIE_DETECTOR_CHANCE: Int = 7000 // 1 out of N

    const val LIE_DETECTOR_MIN_LEVEL: Int = 180

    const val FIELD_UPDATE_FREQ: Long = 500 // 2 Hz

    const val CHAR_UPDATE_FREQ: Long = 250 // 4 Hz

    const val DAILY_RESET_FREQ: Int = 24 * 60 * 60 // 1 day

    const val RANKING_REFRESH_FREQ: Int = 1 // 1 hour

    // World Map Bookmark

    const val WORLD_MAP_BOOKMARK_LENGTH: Int = 30

    // AD Board

    const val MAX_AD_BOARD_MSG_LEN: Int = 40

    @JvmStatic
    fun randomPortalInfernoWolfCoinFormula(dmg: Long): Int {
        if (dmg <= 0) {
            return 0
        } else if (dmg <         400_000_000L) {
            return Util.getRandom(5, 8) // 5 ~ 7 coins
        } else if (dmg <      35_000_000_000L) {
            return Util.getRandom(7, 11) // 7 ~ 10 coins
        } else if (dmg <     500_000_000_000L) {
            return Util.getRandom(8, 12) // 8 ~ 11 coins
        } else if (dmg <   1_500_000_000_000L) {
            return Util.getRandom(11, 15) // 11 ~ 14 coins
        } else if (dmg <   5_000_000_000_000L) {
            return Util.getRandom(13, 17) // 13 ~ 16 coins
        } else if (dmg <   7_500_000_000_000L) {
            return Util.getRandom(19, 23) // 19 ~ 22 coins
        } else if (dmg <  10_700_000_000_000L) {
            return Util.getRandom(20, 26) // 20 ~ 25 coins
        } else {
            return Util.getRandom(23, 30) // 23 ~ 29 coins
        }
    }

    @JvmStatic
    fun randomPortalFrittoCoinFormula(stage: Long): Int {
        if (stage <= 0) {
            return 0
        } else if (stage < 2) {
            return Util.getRandom(3, 6) // 3 ~ 5 coins
        } else if (stage < 3) {
            return Util.getRandom(5, 8) // 5 ~ 8 coins
        } else if (stage < 5) {
            return Util.getRandom(8, 11) // 8 ~ 11 coins
        } else if (stage < 7) {
            return Util.getRandom(9, 14) // 9 ~ 13 coins
        } else if (stage < 9) {
            return Util.getRandom(10, 15) // 10 ~ 14 coins
        } else if (stage < 11) {
            return Util.getRandom(13, 20) // 13 ~ 19 coins
        } else if (stage < 13) {
            return Util.getRandom(14, 22) // 14 ~ 21 coins
        } else {
            return 0
        }
    }

    // Rune

    @JvmField
    val RUNE_USE_RECT: Rect = Rect(-120, -120, 120, 120) // Must be within this rect  to use a Rune

    const val RUNE_RESPAWN_TIME: Int = 15 // minutes

    const val RUNE_COOLDOWN_TIME: Int = 15 // minutes, as GMS

    const val RUNE_ANTIBOT_TIME: Int = 15 // minutes

    const val RUNE_MIN_LEVEL_FOR_ANTIBOT: Int = 150

    const val RUNE_LEVEL_RANGE: Int = 20

    const val DARKNESS_RUNE_NUMBER_OF_ELITE_MOBS_SPAWNED: Int = 3 // number of elites spawned when activating Rune of Darkness

    const val RUNE_NOTICE_TEXT: String = "Free the rune and lift the Elite Boss curse!\\nCurse Stage %d: %d%% reduction of EXP and Drop Rate in effect"

    const val RUNE_LIFTED_TEXT: String = "The Elite Boss curse has been lifted!"

    const val RUNE_CURSE_INTERVAL: Int = 5 * 60 * 1000 // 5 minutes

    // the official Elite Boss curse: EXP/drops x0.5, x0.35, x0.2 and x0 at curse stages 1-4 (5/10/15/20 minutes)

    @JvmField
    val RUNE_CURSE_RATES: IntArray = intArrayOf(100, 50, 35, 20, 0)

    const val RUNE_SPAWN_CHANCE: Int = 100 // out of 10000

    const val LEVEL_RANGE_TO_SPAWN_RUNE: Int = 20

    // BurningField
    // as official: stages 1-10 at +10% EXP each (+100% at most), a stage more for each tick no one is in the map, a
    // stage less for each tick someone is; hunting maps with monsters of level 100 and up

    const val BURNING_FIELD_MAX_LEVEL: Int = 10 //Maximum Burning Field Level

    const val BURNING_FIELD_LEVEL_ON_START: Int = BURNING_FIELD_MAX_LEVEL // maps start fully burning

    const val BURNING_FIELD_TIMER: Int = 15 // minutes: a stage less per tick while someone is in the map

    const val BURNING_FIELD_RISE_TICKS: Int = 1 // empty ticks for a stage more (faster than the official hour)

    const val BURNING_FIELD_MIN_MOB_LEVEL: Int = 100 //Minimum Mob Level for the Field to become a Burning Field

    const val BURNING_FIELD_BONUS_EXP_MULTIPLIER_PER_LEVEL: Int = 10 // multiplied by the BurningField Level  =  Bonus Exp% given

    // Burning characters (Hyper Burning MAX 10-260 then Burning Beyond 260-270), see BurningModule

    const val BURNING_CHAR_MIN_LEVEL: Int = 10

    const val BURNING_CHAR_MAX_LEVEL: Int = 270

    // Combo Kill orbs: GMS gives 500%, 700%, 1,000% and 1,100% of the monster's EXP

    const val BLUE_EXP_ORB_ID: Int = 2023484

    const val BLUE_EXP_ORB_MULT: Double = 5.0

    const val PURPLE_EXP_ORB_ID: Int = 2023494

    const val PURPLE_EXP_ORB_MULT: Double = 7.0

    const val RED_EXP_ORB_ID: Int = 2023495

    const val RED_EXP_ORB_MULT: Double = 10.0

    const val GOLD_EXP_ORB_ID: Int = 2023669

    const val GOLD_EXP_ORB_MULT: Double = 11.0

    // Mob

    const val MOB_SKILL_CHANCE: Int = 20

    const val MOB_ATTACK_CHANCE: Int = 40

    const val NX_DROP_CHANCE: Int = 50 // % of kills that give NX (boss clears always do)

    const val MOB_ATTACK_COOLDOWN_MIN: Int = 3

    const val MOB_ATTACK_COOLDOWN_MAX: Int = 5

    const val MOB_RESUMMON_COOLDOWN: Int = 30 // 2 minutes

    const val STUN_COOLDOWN: Int = 6 // 5 seconds   |  Cooldown on user getting stunned

    const val MOBS_NEAR_YOUR_LEVEL_RANGE: Int = 20 // +- 20 based off chrLv

    // Elite mob

    /** GMS elites are drawn at twice their monster's size (MOB_ENTER_FIELD scale, percent). */
    const val ELITE_MOB_SCALE: Int = 200

    const val ELITE_MOB_RESPAWN_TIME: Int = 150 // seconds

    const val ELITE_MOB_SPAWN_CHANCE: Int = 5 // out of a 1000

    const val ELITE_MOB_DARK_NOTIFICATION: Int = 17

    const val ELITE_BOSS_REQUIRED_KILLS: Int = 20

    const val ELITE_NOTICE_MS: Int = 5000 // elite and Elite Champion map notices (GMS)

    const val ELITE_WOLF_NOTICE_MS: Int = 3000

    @JvmField
    val ELITE_BOSS_TEMPLATES: Array<Int> = arrayOf(8220022, 8220023, 8220024, 8220025, 8220026)

    const val ELITE_BOSS_BGM: String = "Bgm45/Anthem For Heroes"

    const val ELITE_BOSS_HP_RATE: Long = 500 // multiplier for boss' hp compared to the mobs on the map

    const val ELITE_CHAMPION_CYCLIC_COUNT: Int = 5 // every 5 elite mobs, it will spawn a random elite champion

    const val ELITE_CHAMPION_TIME_LIMIT: Int = 150 // 150 seconds

    // Elite Champion

    const val ELITE_CHAMPION_ORB: Int = 2023927

    // FamiliarCodex

    const val FAMILIAR_ORB_VITALITY: Short = 300

    const val ACTIVE_FAMILIARS_SLOTS: Int = 3

    const val BADGE_SLOTS: Int = 8 // amount of badge slots

    const val MAX_FAMILIAR_SLOTS: Int = 2000 // amount of familiars

    const val STARTING_FAMILIAR_SLOTS: Int = 100 // default amount of familiars

    const val MAX_SUMMON_GAUGE: Int = 2000

    const val SUMMON_FAMILIARS_SKILL: Int = 80011951 // Beginner tab skill, sends FAMILIAR_SUMMON_REQUEST

    const val EXP_PER_KILL: Int = 10

    const val MAX_FAMILIAR_LEVEL_U_L: Int = 7

    const val MAX_FAMILIAR_LEVEL_C_R_E: Int = 5

    @JvmField
    val FAMILIAR_AFFECT_NEARBY_ALLIES_RECT: Rect = Rect(-300, -300, 300, 300)

    // Familiar Red Card

    const val RANK_UP_CHANCE: Int = 4 // Chance to rank your familiar up

    const val SECONDARY_LINE_PRIME_CHANCE: Int = 50 // Chance for the second line of familiar potential to be prime when rolled.

    // Megaphone

    const val MEGAPHONE_COOLTIME: Int = 2 * 60 * 1000 // 2 Minutes

    const val AVATAR_MEGAPHONE_COOLTIME: Int = 2 * 60 * 1000 // 2 Minutes

    const val TRIPLE_MEGAPHONE_COOLTIME: Int = 5 * 60 * 1000 // 5 Minutes

    // Party

    const val MAX_PARTY_MOB_LEVEL_DIFF: Int = 5 // x levels lower than mob level

    const val MAX_PARTY_CHR_LEVEL_DIFF: Int = 60 // x levels lower than chr level

    // Hyper Stats

    const val HYPER_STAT_RESET_COST: Long = 10_000_000

    const val HYPER_STAT_PRESET_SWITCH_COST: Long = 2_000_000

    const val HYPER_STATS_MAX_PRESETS: Int = 3

    // Cash Shop

    const val MAX_CS_ITEMS_PER_PAGE: Int = 12

    const val MAX_LOCKER_SIZE: Int = 200

    // Per-request purchase work stays bounded independently of total stored items.

    const val MAX_LOCKER_BATCH_SIZE: Int = 200

    // The native load-locker response reads an unsigned 16-bit entry count.

    private const val MAX_LOCKER_ENTRIES_SENT: Int = 0xFFFF

    /** Cash Inventory entries the client gets and buying stops at; server.properties cashShop.lockerLimit. */
    @JvmStatic
    fun lockerLimit(): Int {
        return Math.max(1, Math.min(MAX_LOCKER_ENTRIES_SENT,
                ServerSettings.getInt("cashShop.lockerLimit", MAX_LOCKER_SIZE)))
    }

    const val MAX_CASH_SHOP_BUY_QUANT: Int = 100

    // Surprise Missions

    const val SURPRISE_MISSIONS_AVAILABLE: Boolean = ServerConstants.VERSION < 272 // removed from GMS in the Ignition update

    const val SURPRISE_MISSION_MIN_LEVEL: Int = 33

    const val SURPRISE_MISSION_CLAIM_REWARD_TIME_LIMIT: Int = 60 // seconds

    const val SURPRISE_MISSION_COOLTIME: Int = 20 * 60 * 1000 // 20 minutes | Cooltime on mission

    const val SURPRISE_MISSION_CHANCE: Int = 5 // chance of succeeding and gaining a mission

    const val SURPRISE_MISSION_TRY_FREQUENCY: Int = 3 // 3 minutes | We try to give mission every 3 minutes

    // Field Ownership

    const val MAP_OWNERSHIP_LOSS_TIME: Long = 10 * 60 * 1000 // 10 minutes

    // START OF Party Quests

    const val PARTY_QUEST_GLOBAL_EXP: Long = 30000000 // The minimum amount of Exp given from a PQ.

    const val NODE_STONE_CRAFT_REQ: Int = 35

    const val DEFAULT_SHOP_SCRIPT: String = "unknown_shop"

    const val MAX_PET_DROP_PICKUP_DIST: Double = 350.0

    const val MAX_AUCTION_QUERY_RESULT_SIZE: Long = 150

    // The client crashes on channel entry when this is a loopback or reserved address (127.0.0.1 and 192.0.2.1 both
    // do): it has to look like an outside game server. The client hook sends the connection to this server either way.

    @JvmField
    val SERVER_IP: ByteArray = byteArrayOf(54, 68, 160.toByte(), 34)

    @JvmStatic
    fun PARTY_QUEST_EXP_FORMULA(chr: Char): Long {; // Exp formula for giving Exp from Party Quests
        return PARTY_QUEST_GLOBAL_EXP * (1 + (chr.getParty().getPartyMembers().size * 100 / chr.getParty().getAvgLevel()))
    }

    // Dojo

    const val DOJO_DUMMY_DURATION: Int = 10 // Dummy will stay alive for [] minutes, after which it will be removed.

    const val DOJO_SPAWM_BOSS_DELAY: Int = 3 // Spawn delay, in seconds, per boss on the Dojo Floors

    // Monster Park

    const val MAX_MONSTER_PARK_RUNS: Byte = 99 // Max Monster Park runs per character

    const val MONSTER_PARK_EXP_QUEST: Int = 99999 // Quest where the Exp for MP runs gets stored.

    const val MONSTER_PARK_ENTRANCE_CHECK_QUEST: Int = 99997 // Quest where the Number of MP runs are stored

    const val MONSTER_PARK_TIME: Int = 10 * 60 // 10minutes

    const val MONSTER_PARK_DAILY_BONUS_QUEST: Int = 99989 // date of the last first-clear-of-the-day bonus

    const val MONSTER_PARK_DAILY_BONUS_MIN: Int = 25 // coins for the first Monster Park clear of the day

    const val MONSTER_PARK_DAILY_BONUS_MAX: Int = 50

    const val MONSTER_PARK_CLEAR_EFFECT: String = "monsterPark/clear" // field effect when a stage is cleared

    // Lord Pirate Party Quest

    const val LORD_PIRATE_QUEST: Int = 99998 // Quest where the NPC state is stored, to close/open portals

    // END OF Party Quests
    //Boss QR Values

    const val EASY_HORNTAIL_QUEST: Int = 99996 // Quest where the Spawn state of horntail's heads is stored

    const val EASY_HILLA_QUEST: Int = 99995 //Quest where the state of hilla portals is stored

    const val ARKARIUM_QUEST: Int = 99994 //Quest wehre difficulty of arkarium is stored

    const val LOADED_DICE_SELECTION: Int = 99990 // Quest where the User's Loaded Dice selection is stored

    // Custom Quest QR Values

    const val EVAN_INTRO: Int = 99992 // Used for portal script "evanRoom1" so script doesn't loop

    const val EVAN_INTRO2: Int = 99993 // Used for portal script "DragonEggNotice" so script doesn't loop

    // Trading

    const val MAX_TRADE_ITEMS: Int = 12 // v271 trade window: slots 0-11 per side (0x141935740)

    // Faming

    const val MIN_LEVEL_TO_FAME: Int = 15

    const val FAME_COOLDOWN: Int = 24 // in hours

    const val FAME_BUFF_ITEM: Int = 2024202

    // Guild

    const val SP_PER_GUILD_LEVEL: Int = 2

    const val CONITRUBITION_PER_EXP: Double = 0.00002

    const val GGP_PER_CONTRIBUTION: Double = 0.3

    const val IGP_PER_CONTRIBUTION: Double = 0.7

    const val GUILD_BBS_RECORDS_PER_PAGE: Int = 6

    const val GGP_FOR_SKILL_RESET: Int = 5

    const val MAX_GUILD_MEMBERS: Int = 200

    // Monster Collection

    const val MOBS_PER_PAGE: Int = 25

    const val MOBS_PER_GROUP: Int = 5

    // V Matrix
    // v265 Etc/VMatrixOption.img/info: equipSlotMin 12 at level 200, equipSlotMax 30, extendLevel 5, extensionMax 5

    const val MAX_NODE_SLOTS: Int = 30

    const val MATRIX_BASE_SLOTS: Int = 12

    const val MATRIX_EXTEND_LEVEL: Int = 5

    const val MATRIX_MAX_PURCHASED_SLOTS: Int = 5

    /**
     * The level that opens each slot, as the client's matrix window (0x1412985a0; the count is 0x141298570:
     * 12 + (level - 200) / 10 + (level - 200) / 5): 12 at 200, then three per 10 levels (205, 210, 210, 215, 220,
     * 220, ...), all 30 at 260.
     */
    @JvmField
    val REQ_LV_BY_MATRIX_SLOT_POS: IntArray = matrixSlotLevels()

    @JvmStatic
    private fun matrixSlotLevels(): IntArray {
        val lv = IntArray(MAX_NODE_SLOTS)
        for (pos in 0 until MAX_NODE_SLOTS) {
            val k = pos + 1 - MATRIX_BASE_SLOTS
            if (k <= 0) {
                lv[pos] = 200
                continue
            }
            val q = k / 3
            val rem = k % 3
            lv[pos] = 200 + 2 * MATRIX_EXTEND_LEVEL * q + (if (rem >= 1) MATRIX_EXTEND_LEVEL else 0) +
                    (if (rem >= 2) MATRIX_EXTEND_LEVEL else 0)
        }
        return lv
    }

    // Nodestone

    const val NODE_SELF_JOB_CHANCE: Int = 75

    const val NODE_ENFORCE_CHANCE: Int = 60

    const val NODE_SKILL_CHANCE: Int = 30

    const val SPECIAL_NODE_ACTIVATION_CD: Int = 30 // 30 seconds

    @JvmField
    val charExp: LongArray = LongArray(300)

    @JvmField
    val traitExp: IntArray = IntArray(100)

    private var enchantSuccessRates: Array<IntArray> = Array(25) { IntArray(2) }

    private var enchantSuccessRatesSuperior: Array<IntArray> = Array(15) { IntArray(2) }

    @JvmField
    val MAX_CHAR_LEVEL: Int = charExp.size

    // Auction

    const val AUCTION_LIST_TIME: Long = 24 // hours

    const val AUCTION_DEPOSIT_AMOUNT: Long = 2000

    const val AUCTION_MIN_PRICE: Long = 50

    const val AUCTION_TAX: Double = 0.95 // 5%

    // Skills

    const val TIME_LEAP_QR_KEY: Int = 99996 // Quest where personal Time Leap CDs get stored

    const val COOLTIME_THRESHOLD_MS: Int = 10000 // When switch from reduceCooltime to reduceCooltimeR  is

    /** each 200 ms of a flat cooldown cut left unused below COOLTIME_THRESHOLD_MS becomes 1% */
    const val UNUSED_COOLTIME_MS_PER_PERCENT: Int = 200

    const val NO_REDUCE_COOLTIME_CD_MS: Int = 5000 // if cd is below  this  cdReductions wont apply

    //Merchant

    const val MAX_MERCHANT_VISITORS: Int = 6

    const val MAX_MERCHANT_SLOTS: Int = 16

    // Starforce

    private val STARFORCE_LEVELS: Array<IntArray> = arrayOf(        intArrayOf(Int.MAX_VALUE, -1), // per equip
            intArrayOf(137, (if (ServerConstants.VERSION >= 197) 20 else 13)),
            intArrayOf(127, (if (ServerConstants.VERSION >= 197) 15 else 12)),
            intArrayOf(117, 10),
            intArrayOf(107, 8),
            intArrayOf(95, 5),
        )

    private val STARFORCE_LEVELS_SUPERIOR: Array<IntArray> = arrayOf(
            intArrayOf(Int.MAX_VALUE, 15),
            intArrayOf(137, 12),
            intArrayOf(127, 10),
            intArrayOf(117, 8),
            intArrayOf(107, 5),
            intArrayOf(95, 3),
        )

    // Harvesting

    private val gatherDrops: MutableMap<Int, MutableMap<Int, Int>> = HashMap() // reactorId -> item -> drop chance (out of 100)

    const val HARVEST_HERB_START: Int = 100000

    const val HARVEST_HERB_END: Int = 100013

    const val HARVEST_VEIN_START: Int = 200000

    const val HARVEST_VEIN_END: Int = 200013

    const val MIN_LEVEL_FOR_HIGH_LEVEL_HARVESTING: Int = 130

    const val MAX_HARVESTABLE_REACTORS: Int = 3

    const val CLARY_SAGE: Int = 4022022

    const val FADED_SILVER_ORE: Int = 4010008

    const val LECTURE_HARVEST_NODE: Int = 10

    const val LECTURE_HARVEST_CHANCE: Int = 100

    /** Whether to suppress gathering nodes on the field. */
    const val CRAFTING_RETIRED: Boolean = false

    const val HARVEST_TIMER: Int = 3 // every 3 minutes

    const val MAX_TRAIT_EXP: Int = 93_596

    const val EMOTICON_SLOTS: Int = 28 // size of EMOTICONS

    const val EMOTICON_SHORTCUT_SLOTS: Int = 10

    @JvmField
    val EMOTICON_BASES: IntArray = intArrayOf(1008, 1009, 1010, 1011, 1012)

    @JvmField
    val EMOTICONS: IntArray = intArrayOf(
            10080001,
            10080002,
            10080003,
            10080004,
            10080005,
            10080006,
            10080007,
            10080008,
            10080009,
            10080010,
            10090001,
            10090002,
            10090003,
            10090004,
            10100001,
            10100002,
            10100003,
            10100004,
            10100005,
            10100006,
            10110001,
            10110002,
            10110003,
            10110004,
            10120001,
            10120002,
            10120003,
            10120004,
    )

    init {
        initCharExp()
        initTraitExp()
        initEnchantRates()
        initEnchantRatesSuperior()
        initGatherDrops()
    }

    /** The Quick Move button's "Menu" entry (the boat NPC's icon): opens @menu (see MigrationHandler). */
    const val MENU_QUICK_MOVE_NPC: Int = 9072302

    /** Mr. Wang: a Portable Storage item with this NPC opens storage, not a shop */
    const val STORAGE_NPC: Int = 1022005

    /** The Quick Move button's entries: GMS v272's list (resources/data/quick-move-entries.tsv). */
    private val QUICK_MOVE_ENTRIES: Supplier<List<QuickMoveInfo>> =
            DataTable.cached("quick-move-entries") { t ->
                val entries = mutableListOf<QuickMoveInfo>()
                for (r in t.rows()) {
                    entries.add(QuickMoveInfo.gms(r.i("code"), r.i("npc"), r.i("level"), r.i("quest"), r.str("title"),
                                    r.str("tooltip"), r.str("requirement"), r.str("gms_script"), r.str("run_script"))
                            .withAfterNpc(r.i("after_npc"))
                            .withRunNpc(r.i("run_npc", 0)))
                }
                Collections.unmodifiableList(entries)
            }

    @JvmStatic
    fun getQuickMoveInfos(): List<QuickMoveInfo> {
        return QUICK_MOVE_ENTRIES.get()
    }

    // EXP to the next level, index = level: the v271 client's own table (so the bar and the server agree).
    // v271 lowered levels 210-259; the rest matches v265.
    // In a holder class: initCharExp runs from a static block above, before a plain field here would be set.
    private object V271Exp {
        val TABLE: LongArray = longArrayOf(
            0L, 15L, 34L, 57L, 92L, 135L,
            372L, 560L, 840L, 1242L, 1242L, 1242L,
            1242L, 1242L, 1242L, 1490L, 1788L, 2145L,
            2574L, 3088L, 3705L, 4446L, 5335L, 6402L,
            7682L, 9218L, 11061L, 13273L, 15927L, 19112L,
            19112L, 19112L, 19112L, 19112L, 19112L, 22934L,
            27520L, 33024L, 39628L, 47553L, 51357L, 55465L,
            59902L, 64694L, 69869L, 75458L, 81494L, 88013L,
            95054L, 102658L, 110870L, 119739L, 129318L, 139663L,
            150836L, 162902L, 175934L, 190008L, 205208L, 221624L,
            221624L, 221624L, 221624L, 221624L, 221624L, 238245L,
            256113L, 275321L, 295970L, 318167L, 342029L, 367681L,
            395257L, 424901L, 456768L, 488741L, 522952L, 559558L,
            598727L, 640637L, 685481L, 733464L, 784806L, 839742L,
            898523L, 961419L, 1028718L, 1100728L, 1177778L, 1260222L,
            1342136L, 1429374L, 1522283L, 1621231L, 1726611L, 1838840L,
            1958364L, 2085657L, 2221224L, 2365603L, 2365603L, 2365603L,
            2365603L, 2365603L, 2365603L, 2519367L, 2683125L, 2857528L,
            3043267L, 3241079L, 3451749L, 3676112L, 3915059L, 4169537L,
            4440556L, 4729192L, 5036589L, 5363967L, 5712624L, 6083944L,
            6479400L, 6900561L, 7349097L, 7826788L, 8335529L, 8877338L,
            9454364L, 10068897L, 10723375L, 11420394L, 12162719L, 12953295L,
            13795259L, 14691950L, 15646926L, 16663976L, 17747134L, 18900697L,
            20129242L, 21437642L, 22777494L, 24201087L, 25713654L, 27320757L,
            29028304L, 30842573L, 32770233L, 34818372L, 36994520L, 39306677L,
            41763344L, 44373553L, 47146900L, 50093581L, 53224429L, 56550955L,
            60085389L, 63840725L, 67830770L, 72070193L, 76574580L, 81360491L,
            86445521L, 91848366L, 97588888L, 103688193L, 110168705L, 117054249L,
            124370139L, 132143272L, 138750435L, 145687956L, 152972353L, 160620970L,
            168652018L, 177084618L, 185938848L, 195235790L, 204997579L, 215247457L,
            226009829L, 237310320L, 249175836L, 261634627L, 274716358L, 288452175L,
            302874783L, 318018522L, 333919448L, 350615420L, 368146191L, 386553500L,
            405881175L, 426175233L, 447483994L, 469858193L, 493351102L, 518018657L,
            543919589L, 571115568L, 2207026470L, 2471869646L, 2768494003L, 3100713283L,
            3472798876L, 3889534741L, 4356278909L, 4879032378L, 5464516263L, 6120258214L,
            7344309856L, 8152183940L, 9048924173L, 10044305832L, 11149179473L, 13379015367L,
            14583126750L, 15895608157L, 17326212891L, 18885572051L, 22662686461L, 24249074513L,
            25946509728L, 27762765408L, 29706158986L, 35647390783L, 38142708137L, 40812697706L,
            43669586545L, 46726457603L, 56071749123L, 57753901596L, 59486518643L, 61271114202L,
            63109247628L, 75731097153L, 78003030067L, 80343120969L, 82753414598L, 85236017035L,
            102283220442L, 105351717055L, 108512268566L, 111767636622L, 115120665720L, 138144798864L,
            142289142829L, 146557817113L, 150954551626L, 155483188174L, 186579825808L, 192177220582L,
            197942537199L, 203880813314L, 209997237713L, 216297154844L, 222786069489L, 229469651573L,
            236353741120L, 243444353353L, 1731919984062L, 1749239183902L, 1766731575741L, 1784398891498L,
            1802242880412L, 2342915744535L, 2366344901980L, 2390008350999L, 2413908434508L, 2438047518853L,
            5412465491853L, 5466590146771L, 5521256048238L, 5576468608720L, 5632233294807L, 11377111255510L,
            12514822381061L, 13766304619167L, 15142935081083L, 16657228589191L, 33647601750165L, 37012361925181L,
            40713598117699L, 44784957929468L, 49263453722414L, 99512176519276L, 109463394171203L, 120409733588323L,
            132450706947155L, 145695777641870L, 294305470836577L, 323736017920234L, 356109619712257L, 391720581683482L,
            430892639851830L, 870403132500696L, 957443445750765L, 1053187790325841L, 1158506569358425L, 1737759854037637L,
        )
    }

    @JvmStatic
    private fun initCharExp() {
        V271Exp.TABLE.copyInto(charExp, 0, 0, charExp.size)
    }

    @JvmStatic
    private fun initTraitExp() {
        traitExp[0] = 20
        traitExp[1] = 26
        traitExp[2] = 34
        traitExp[3] = 44
        traitExp[4] = 57
        traitExp[5] = 74
        traitExp[6] = 96
        traitExp[7] = 125
        traitExp[8] = 163
        traitExp[9] = 212
        traitExp[10] = 233
        traitExp[11] = 256
        traitExp[12] = 282
        traitExp[13] = 310
        traitExp[14] = 341
        traitExp[15] = 375
        traitExp[16] = 413
        traitExp[17] = 454
        traitExp[18] = 499
        traitExp[19] = 549
        traitExp[20] = 565
        traitExp[21] = 582
        traitExp[22] = 599
        traitExp[23] = 617
        traitExp[24] = 636
        traitExp[25] = 655
        traitExp[26] = 675
        traitExp[27] = 695
        traitExp[28] = 716
        traitExp[29] = 737
        traitExp[30] = 748
        traitExp[31] = 759
        traitExp[32] = 770
        traitExp[33] = 782
        traitExp[34] = 794
        traitExp[35] = 806
        traitExp[36] = 818
        traitExp[37] = 830
        traitExp[38] = 842
        traitExp[39] = 855
        traitExp[40] = 868
        traitExp[41] = 881
        traitExp[42] = 894
        traitExp[43] = 907
        traitExp[44] = 921
        traitExp[45] = 935
        traitExp[46] = 949
        traitExp[47] = 963
        traitExp[48] = 977
        traitExp[49] = 992
        traitExp[50] = 1007
        traitExp[51] = 1022
        traitExp[52] = 1037
        traitExp[53] = 1053
        traitExp[54] = 1069
        traitExp[55] = 1085
        traitExp[56] = 1101
        traitExp[57] = 1118
        traitExp[58] = 1135
        traitExp[59] = 1152
        traitExp[60] = 1169
        traitExp[61] = 1187
        traitExp[62] = 1205
        traitExp[63] = 1223
        traitExp[64] = 1241
        traitExp[65] = 1260
        traitExp[66] = 1279
        traitExp[67] = 1298
        traitExp[68] = 1317
        traitExp[69] = 1337
        traitExp[70] = 1341
        traitExp[71] = 1345
        traitExp[72] = 1349
        traitExp[73] = 1353
        traitExp[74] = 1357
        traitExp[75] = 1361
        traitExp[76] = 1365
        traitExp[77] = 1369
        traitExp[78] = 1373
        traitExp[79] = 1377
        traitExp[80] = 1381
        traitExp[81] = 1385
        traitExp[82] = 1389
        traitExp[83] = 1393
        traitExp[84] = 1397
        traitExp[85] = 1401
        traitExp[86] = 1405
        traitExp[87] = 1409
        traitExp[88] = 1413
        traitExp[89] = 1417
        traitExp[90] = 1421
        traitExp[91] = 1425
        traitExp[92] = 1429
        traitExp[93] = 1433
        traitExp[94] = 1437
        traitExp[95] = 1441
        traitExp[96] = 1445
        traitExp[97] = 1449
        traitExp[98] = 1453
        traitExp[99] = 1457
    }

    @JvmStatic
    fun getTraitLevel(currentExp: Int): Int {
        var i = 0
        var exp = currentExp
        while (exp > 0 && i < 100) {
            exp -= traitExp[i]
            i++
        }
        return if (exp >= 0) i else i - 1 // currentExp > 0 = reached a level exactly or above max level
    }

    @JvmStatic
    fun getTraitHPMP(level: Int): Int {
        if(level <= 4) { return 0
}
        if(level <= 9) { return 100
}
        if(level <=14) { return 200
}
        if(level <= 19) { return 300
}
        if(level <= 24) { return 400
}
        if(level <= 29) { return 500
}
        if(level <= 34) { return 600
}
        if(level <= 39) { return 700
}
        if(level <= 44) { return 800
}
        if(level <= 49) { return 900
}
        if(level <= 54) { return 1000
}
        if(level <= 59) { return 1100
}
        if(level <= 65) { return 1200
}
        if(level <= 69) { return 1300
}
        if(level <= 74) { return 1400
}
        if(level <= 79) { return 1500
}
        if(level <= 84) { return 1600
}
        if(level <= 89) { return 1700
}
        if(level <= 94) { return 1800
}
        if(level <= 99) { return 1900
}
        return 2000
    }

    @JvmStatic
    fun getMaxStars(equip: Equip): Int {
        if (equip.getInfo() == null) {
            return 0
        }
        var level: Int = equip.getReqLevel() + equip.getiIncReq().toInt()
        val superior = equip.getInfo().isSuperiorEqp()
        val exceptionStars = ItemConstants.getItemStarLimit(equip.getItemId())
        if (exceptionStars != -1) {
            return exceptionStars
        }
        if (superior) {
            if (level < 95) {
                return 3
            } else if (level < 107) {
                return 5
            } else if (level < 117) {
                return 8
            } else if (level < 127) {
                return 10
            } else if (level < 137) {
                return 12
            } else {
                return 15
            }
        } else {; // GMS v265 (30-star system): 0-94 5, 95-107 8, 108-117 10, 118-127 15, 128-137 20, 138+ 30
            if (level < 95) {
                return 5
            } else if (level < 108) {
                return 8
            } else if (level < 118) {
                return 10
            } else if (level < 128) {
                return 15
            } else if (level < 138) {
                return 20
            } else {
                return 30
            }
        }
    }

    /**
     * Which normal-item Star Force table is used while star_force_always_succeeds is off. true: the GMS v265 table
     * (30-star system, MapleStory Wiki "Star Force Enhancement"; failures keep the star; the window's success
     * is x1.05, see {@link #rollStarForce}). false: the older 25-star-era GMS table (failures above 10 stars drop one,
     * except at 15 and 20).
     */
    const val STAR_FORCE_WIKI_2024_RATES: Boolean = true

    // success / destroy, out of 1000, per star (0 -> 1 first); the rest of each attempt is a failure. Methods, not
    // fields: the static block that loads them runs before fields declared further down are set

    @JvmStatic
    private fun starForceRates2024(): Array<IntArray> {
        return arrayOf(
                intArrayOf(950, 0), intArrayOf(900, 0), intArrayOf(850, 0), intArrayOf(850, 0), intArrayOf(800, 0), // 0 -> 5
                intArrayOf(750, 0), intArrayOf(700, 0), intArrayOf(650, 0), intArrayOf(600, 0), intArrayOf(550, 0), // 5 -> 10
                intArrayOf(500, 0), intArrayOf(450, 0), intArrayOf(400, 0), intArrayOf(350, 0), intArrayOf(300, 0), // 10 -> 15
                intArrayOf(300, 21), intArrayOf(300, 21), intArrayOf(150, 68), intArrayOf(150, 68), intArrayOf(150, 85), // 15 -> 20
                intArrayOf(300, 105), intArrayOf(150, 128), intArrayOf(150, 170), intArrayOf(100, 180), intArrayOf(100, 180), // 20 -> 25 (21 -> 22 destroy is 12.75%)
                intArrayOf(100, 180), intArrayOf(70, 186), intArrayOf(50, 190), intArrayOf(30, 194), intArrayOf(10, 198), // 25 -> 30
        )
    }

    // GMS v265 (Etc/GL_StarforceRecovery.img): the star count a destroyed item's trace comes back with

    @JvmStatic
    fun getStarForceRecoveryStars(equip: Equip, starsWhenDestroyed: Int): Int {
        if (equip.getInfo() != null && equip.getInfo().isSuperiorEqp()) {
            return 0
        }
        if (starsWhenDestroyed >= 26) {
            return 20
        } else if (starsWhenDestroyed >= 23) {
            return 19
        } else if (starsWhenDestroyed >= 21) {
            return 17
        } else if (starsWhenDestroyed == 20) {
            return 15
        } else if (starsWhenDestroyed >= 15) {
            return 12
        }
        return starsWhenDestroyed
    }

    @JvmStatic
    private fun starForceRates25Star(): Array<IntArray> {
        return arrayOf(
                intArrayOf(950, 0), intArrayOf(900, 0), intArrayOf(850, 0), intArrayOf(850, 0), intArrayOf(800, 0), // 0 -> 5
                intArrayOf(750, 0), intArrayOf(700, 0), intArrayOf(650, 0), intArrayOf(600, 0), intArrayOf(550, 0), // 5 -> 10
                intArrayOf(500, 0), intArrayOf(450, 0), intArrayOf(400, 6), intArrayOf(350, 13), intArrayOf(300, 14), // 10 -> 15
                intArrayOf(300, 21), intArrayOf(300, 21), intArrayOf(300, 21), intArrayOf(300, 28), intArrayOf(300, 28), // 15 -> 20
                intArrayOf(300, 70), intArrayOf(300, 70), intArrayOf(30, 194), intArrayOf(20, 294), intArrayOf(10, 396), // 20 -> 25
        )
    }

    @JvmStatic
    private fun initEnchantRates() {
        enchantSuccessRates = if (STAR_FORCE_WIKI_2024_RATES) starForceRates2024() else starForceRates25Star()
    }

    @JvmStatic
    private fun initEnchantRatesSuperior() {
        // superior (Tyrant) items: the wiki has no table for them, so these stay the GMS rates (hyperEnchant_superior);
        // a failure drops a star. {success, destroyed share of a failure}, both out of 1000: GMS's shares (15%, 25%)
        // are not whole tenths of an attempt, so the share is kept, not the chance per attempt
        enchantSuccessRatesSuperior = arrayOf(
                intArrayOf(500, 0), // 0 -> 1
                intArrayOf(500, 0),
                intArrayOf(450, 0),
                intArrayOf(400, 0),
                intArrayOf(400, 0),
                intArrayOf(400, 30), // 5 -> 6
                intArrayOf(400, 50),
                intArrayOf(400, 70),
                intArrayOf(400, 100),
                intArrayOf(370, 150),
                intArrayOf(350, 200), // 10 -> 11
                intArrayOf(350, 250),
                intArrayOf(30, 500),
                intArrayOf(20, 500),
                intArrayOf(10, 500),
        )
    }

    @JvmStatic
    private fun initGatherDrops() {
        // Map: reactorId -> item -> drop % (out of 100)
        // Base Herbs
        // Silver Herb
        val silverHerbDropMap = HashMap<Int, Int>()
        silverHerbDropMap.put(4022000, 80)
        silverHerbDropMap.put(4022001, 80)
        silverHerbDropMap.put(4023000, 80)
        silverHerbDropMap.put(4023001, 80)
        gatherDrops.put(HARVEST_HERB_START, silverHerbDropMap)
        // Magenta Herb
        val magentaHerbDropMap = HashMap<Int, Int>()
        magentaHerbDropMap.put(4022002, 80)
        magentaHerbDropMap.put(4022003, 80)
        magentaHerbDropMap.put(4023002, 80)
        magentaHerbDropMap.put(4023003, 80)
        gatherDrops.put(HARVEST_HERB_START + 1, magentaHerbDropMap)
        // Blue Herb
        val blueHerbDropMap = HashMap<Int, Int>()
        blueHerbDropMap.put(4022004, 80)
        blueHerbDropMap.put(4022005, 80)
        blueHerbDropMap.put(4023004, 80)
        blueHerbDropMap.put(4023005, 80)
        gatherDrops.put(HARVEST_HERB_START + 2, blueHerbDropMap)
        // Brown Herb
        val brownHerbDropMap = HashMap<Int, Int>()
        brownHerbDropMap.put(4022006, 80)
        brownHerbDropMap.put(4022007, 80)
        brownHerbDropMap.put(4023006, 80)
        brownHerbDropMap.put(4023007, 80)
        gatherDrops.put(HARVEST_HERB_START + 3, brownHerbDropMap)
        // Emerald Herb
        val emeraldHerbDropMap = HashMap<Int, Int>()
        emeraldHerbDropMap.put(4022008, 80)
        emeraldHerbDropMap.put(4022009, 80)
        emeraldHerbDropMap.put(4022010, 80)
        emeraldHerbDropMap.put(4023008, 80)
        emeraldHerbDropMap.put(4023009, 80)
        emeraldHerbDropMap.put(4023010, 80)
        gatherDrops.put(HARVEST_HERB_START + 4, emeraldHerbDropMap)
        // Gold Herb
        val goldHerbDropMap = HashMap<Int, Int>()
        goldHerbDropMap.put(4022011, 80)
        goldHerbDropMap.put(4022012, 80)
        goldHerbDropMap.put(4023011, 80)
        goldHerbDropMap.put(4023012, 80)
        gatherDrops.put(HARVEST_HERB_START + 5, goldHerbDropMap)
        // Aquamarine Herb
        val aquamarineHerbDropMap = HashMap<Int, Int>()
        aquamarineHerbDropMap.put(4022013, 80)
        aquamarineHerbDropMap.put(4022014, 80)
        aquamarineHerbDropMap.put(4023013, 80)
        aquamarineHerbDropMap.put(4023014, 80)
        gatherDrops.put(HARVEST_HERB_START + 6, aquamarineHerbDropMap)
        // Red Herb
        val redHerbDropMap = HashMap<Int, Int>()
        redHerbDropMap.put(4022015, 80)
        redHerbDropMap.put(4022016, 80)
        redHerbDropMap.put(4023015, 80)
        redHerbDropMap.put(4023016, 80)
        gatherDrops.put(HARVEST_HERB_START + 7, redHerbDropMap)
        // Black Herb
        val blackHerbDropMap = HashMap<Int, Int>()
        blackHerbDropMap.put(4022017, 80)
        blackHerbDropMap.put(4022018, 80)
        blackHerbDropMap.put(4023017, 80)
        blackHerbDropMap.put(4023018, 80)
        gatherDrops.put(HARVEST_HERB_START + 8, blackHerbDropMap)
        // Purple Herb
        val purpleHerbDropMap = HashMap<Int, Int>()
        purpleHerbDropMap.put(4022019, 80)
        purpleHerbDropMap.put(4022020, 80)
        purpleHerbDropMap.put(4022021, 80)
        purpleHerbDropMap.put(4023019, 80)
        purpleHerbDropMap.put(4023020, 80)
        purpleHerbDropMap.put(4023021, 80)
        gatherDrops.put(HARVEST_HERB_START + 9, purpleHerbDropMap)
        // Gold Flower, oils 6-8
        val goldFlowerDropMap = HashMap<Int, Int>()
        goldFlowerDropMap.put(4022011, 80)
        goldFlowerDropMap.put(4022012, 80)
        goldFlowerDropMap.put(4022013, 80)
        goldFlowerDropMap.put(4022014, 80)
        goldFlowerDropMap.put(4022015, 60)
        goldFlowerDropMap.put(4022016, 50)
        goldFlowerDropMap.put(4023011, 80)
        goldFlowerDropMap.put(4023012, 80)
        goldFlowerDropMap.put(4023013, 80)
        goldFlowerDropMap.put(4023014, 80)
        goldFlowerDropMap.put(4023015, 60)
        goldFlowerDropMap.put(4023016, 50)
        goldFlowerDropMap.put(4021021, 10)
        goldFlowerDropMap.put(4007000, 30)
        goldFlowerDropMap.put(4007001, 30)
        goldFlowerDropMap.put(4007002, 30)
        goldFlowerDropMap.put(4007003, 30)
        goldFlowerDropMap.put(4007004, 30)
        goldFlowerDropMap.put(4007005, 30)
        goldFlowerDropMap.put(4007006, 30)
        goldFlowerDropMap.put(4007007, 30)
        goldFlowerDropMap.put(4021022, 50)
        goldFlowerDropMap.put(4023023, 50)
        goldFlowerDropMap.put(4023024, 10)
        goldFlowerDropMap.put(4022023, 50)
        goldFlowerDropMap.put(4022024, 10)
        goldFlowerDropMap.put(4020009, 20)
        goldFlowerDropMap.put(2048717, 5)
        goldFlowerDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_HERB_START + 11, goldFlowerDropMap)
        // Mysterious Herb, oils 7-10
        val mysteriousHerbDropMap = HashMap<Int, Int>()
        mysteriousHerbDropMap.put(4022013, 40)
        mysteriousHerbDropMap.put(4022014, 50)
        mysteriousHerbDropMap.put(4022015, 80)
        mysteriousHerbDropMap.put(4022016, 80)
        mysteriousHerbDropMap.put(4022017, 90)
        mysteriousHerbDropMap.put(4022018, 90)
        mysteriousHerbDropMap.put(4022019, 90)
        mysteriousHerbDropMap.put(4022020, 90)
        mysteriousHerbDropMap.put(4023013, 40)
        mysteriousHerbDropMap.put(4023014, 50)
        mysteriousHerbDropMap.put(4023015, 80)
        mysteriousHerbDropMap.put(4023016, 80)
        mysteriousHerbDropMap.put(4023017, 90)
        mysteriousHerbDropMap.put(4023018, 90)
        mysteriousHerbDropMap.put(4023019, 90)
        mysteriousHerbDropMap.put(4023020, 90)
        mysteriousHerbDropMap.put(4007000, 30)
        mysteriousHerbDropMap.put(4007001, 30)
        mysteriousHerbDropMap.put(4007002, 30)
        mysteriousHerbDropMap.put(4007003, 30)
        mysteriousHerbDropMap.put(4007004, 30)
        mysteriousHerbDropMap.put(4007005, 30)
        mysteriousHerbDropMap.put(4007006, 30)
        mysteriousHerbDropMap.put(4007007, 30)
        mysteriousHerbDropMap.put(4022023, 50)
        mysteriousHerbDropMap.put(4021022, 50)
        mysteriousHerbDropMap.put(4021021, 10)
        mysteriousHerbDropMap.put(4023023, 50)
        mysteriousHerbDropMap.put(4023024, 10)
        mysteriousHerbDropMap.put(4020009, 20)
        mysteriousHerbDropMap.put(2048717, 5)
        mysteriousHerbDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_HERB_START + 12, mysteriousHerbDropMap)
        // Mysterious Legendary Herb, oils 8-10
        val mysteriousLegendaryHerbDropMap = HashMap<Int, Int>()
        mysteriousLegendaryHerbDropMap.put(4022013, 40)
        mysteriousLegendaryHerbDropMap.put(4022014, 50)
        mysteriousLegendaryHerbDropMap.put(4022015, 80)
        mysteriousLegendaryHerbDropMap.put(4022016, 80)
        mysteriousLegendaryHerbDropMap.put(4022017, 95)
        mysteriousLegendaryHerbDropMap.put(4022018, 95)
        mysteriousLegendaryHerbDropMap.put(4022019, 95)
        mysteriousLegendaryHerbDropMap.put(4022020, 95)
        mysteriousLegendaryHerbDropMap.put(4022021, 50)
        mysteriousLegendaryHerbDropMap.put(4023013, 40)
        mysteriousLegendaryHerbDropMap.put(4023014, 50)
        mysteriousLegendaryHerbDropMap.put(4023015, 80)
        mysteriousLegendaryHerbDropMap.put(4023016, 80)
        mysteriousLegendaryHerbDropMap.put(4023017, 95)
        mysteriousLegendaryHerbDropMap.put(4023018, 95)
        mysteriousLegendaryHerbDropMap.put(4023019, 95)
        mysteriousLegendaryHerbDropMap.put(4023020, 95)
        mysteriousLegendaryHerbDropMap.put(4023021, 50)
        mysteriousLegendaryHerbDropMap.put(4021022, 50)
        mysteriousLegendaryHerbDropMap.put(4021021, 10)
        mysteriousLegendaryHerbDropMap.put(4007000, 30)
        mysteriousLegendaryHerbDropMap.put(4007001, 30)
        mysteriousLegendaryHerbDropMap.put(4007002, 30)
        mysteriousLegendaryHerbDropMap.put(4007003, 30)
        mysteriousLegendaryHerbDropMap.put(4007004, 30)
        mysteriousLegendaryHerbDropMap.put(4007005, 30)
        mysteriousLegendaryHerbDropMap.put(4007006, 30)
        mysteriousLegendaryHerbDropMap.put(4007007, 30)
        mysteriousLegendaryHerbDropMap.put(4022023, 50)
        mysteriousLegendaryHerbDropMap.put(4023023, 50)
        mysteriousLegendaryHerbDropMap.put(4023024, 10)
        mysteriousLegendaryHerbDropMap.put(4020009, 20)
        mysteriousLegendaryHerbDropMap.put(2048717, 5)
        mysteriousLegendaryHerbDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_HERB_START + 13, mysteriousLegendaryHerbDropMap)
        // Base Veins
        // Silver Vein
        val silverVeinDropMap = HashMap<Int, Int>()
        silverVeinDropMap.put(4034815, 80)
        silverVeinDropMap.put(4010001, 80)
        gatherDrops.put(HARVEST_VEIN_START, silverVeinDropMap)
        // Saffron's Herb Field (910001001) and Cole's Mine (910001002), the Ardentmill lectures' fields: the second
        // Silver Herb (100010) and Silver Vein (200010) of Reactor.wz, level 1 and placed on no map, give the lectures'
        // Clary Sage and Faded Silver Ore ("Obtain 1 Clary Sage by harvesting Silver Herb in Saffron's Herb Field",
        // "... Faded Silver Ore by harvesting Silver Vein in Cole's Mine", quests 3195-3198). field/ardentmill_farm.py
        val lectureHerbDropMap = HashMap<Int, Int>()
        lectureHerbDropMap.put(CLARY_SAGE, LECTURE_HARVEST_CHANCE)
        gatherDrops.put(HARVEST_HERB_START + LECTURE_HARVEST_NODE, lectureHerbDropMap)
        val lectureVeinDropMap = HashMap<Int, Int>()
        lectureVeinDropMap.put(FADED_SILVER_ORE, LECTURE_HARVEST_CHANCE)
        gatherDrops.put(HARVEST_VEIN_START + LECTURE_HARVEST_NODE, lectureVeinDropMap)
        // Magenta Vein
        val magentaVeinDropMap = HashMap<Int, Int>()
        magentaVeinDropMap.put(4010005, 80)
        magentaVeinDropMap.put(4020001, 80)
        gatherDrops.put(HARVEST_VEIN_START + 1, magentaVeinDropMap)
        // Blue Vein
        val blueVeinDropMap = HashMap<Int, Int>()
        blueVeinDropMap.put(4020005, 80)
        blueVeinDropMap.put(4010001, 80)
        gatherDrops.put(HARVEST_VEIN_START + 2, blueVeinDropMap)
        // Brown Vein
        val brownVeinDropMap = HashMap<Int, Int>()
        brownVeinDropMap.put(4010000, 80)
        brownVeinDropMap.put(4010003, 80)
        gatherDrops.put(HARVEST_VEIN_START + 3, brownVeinDropMap)
        // Emerald Vein
        val emeraldVeinDropMap = HashMap<Int, Int>()
        emeraldVeinDropMap.put(4020003, 80)
        emeraldVeinDropMap.put(4010002, 80)
        emeraldVeinDropMap.put(4004002, 80)
        gatherDrops.put(HARVEST_VEIN_START + 4, emeraldVeinDropMap)
        // Gold Vein
        val goldVeinDropMap = HashMap<Int, Int>()
        goldVeinDropMap.put(4010006, 80)
        goldVeinDropMap.put(4020006, 80)
        gatherDrops.put(HARVEST_VEIN_START + 5, goldVeinDropMap)
        // Aquamarine Vein
        val aquamarineVeinDropMap = HashMap<Int, Int>()
        aquamarineVeinDropMap.put(4020002, 80)
        aquamarineVeinDropMap.put(4020007, 80)
        gatherDrops.put(HARVEST_VEIN_START + 6, aquamarineVeinDropMap)
        // Red Vein
        val redVeinDropMap = HashMap<Int, Int>()
        redVeinDropMap.put(4004000, 80)
        redVeinDropMap.put(4020000, 80)
        gatherDrops.put(HARVEST_VEIN_START + 7, redVeinDropMap)
        // Black Vein
        val blackVeinDropMap = HashMap<Int, Int>()
        blackVeinDropMap.put(4020008, 80)
        blackVeinDropMap.put(4004004, 80)
        gatherDrops.put(HARVEST_VEIN_START + 8, blackVeinDropMap)
        // Purple Vein
        val purpleVeinDropMap = HashMap<Int, Int>()
        purpleVeinDropMap.put(4004001, 80)
        purpleVeinDropMap.put(4004003, 80)
        purpleVeinDropMap.put(4010007, 80)
        gatherDrops.put(HARVEST_VEIN_START + 9, purpleVeinDropMap)
        // Heartstone, gems 6-8
        val heartstoneDropMap = HashMap<Int, Int>()
        heartstoneDropMap.put(4011006, 80)
        heartstoneDropMap.put(4021006, 80)
        heartstoneDropMap.put(4021002, 80)
        heartstoneDropMap.put(4021007, 80)
        heartstoneDropMap.put(4005000, 60)
        heartstoneDropMap.put(4021000, 50)
        heartstoneDropMap.put(4021021, 10)
        heartstoneDropMap.put(4007000, 30)
        heartstoneDropMap.put(4007001, 30)
        heartstoneDropMap.put(4007002, 30)
        heartstoneDropMap.put(4007003, 30)
        heartstoneDropMap.put(4007004, 30)
        heartstoneDropMap.put(4007005, 30)
        heartstoneDropMap.put(4007006, 30)
        heartstoneDropMap.put(4007007, 30)
        heartstoneDropMap.put(4011010, 50)
        heartstoneDropMap.put(4021022, 50)
        heartstoneDropMap.put(4023023, 50)
        heartstoneDropMap.put(4023024, 10)
        heartstoneDropMap.put(4020009, 20)
        heartstoneDropMap.put(2048717, 5)
        heartstoneDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_VEIN_START + 11, heartstoneDropMap)
        // Mysterious Vein, oils 7-10
        val mysteriousVeinDropMap = HashMap<Int, Int>()
        mysteriousVeinDropMap.put(4011006, 40)
        mysteriousVeinDropMap.put(4021006, 50)
        mysteriousVeinDropMap.put(4021002, 80)
        mysteriousVeinDropMap.put(4021007, 80)
        mysteriousVeinDropMap.put(4005000, 90)
        mysteriousVeinDropMap.put(4021000, 90)
        mysteriousVeinDropMap.put(4005004, 90)
        mysteriousVeinDropMap.put(4021008, 90)
        mysteriousVeinDropMap.put(4011010, 50)
        mysteriousVeinDropMap.put(4021022, 50)
        mysteriousVeinDropMap.put(4021021, 10)
        mysteriousVeinDropMap.put(4007000, 30)
        mysteriousVeinDropMap.put(4007001, 30)
        mysteriousVeinDropMap.put(4007002, 30)
        mysteriousVeinDropMap.put(4007003, 30)
        mysteriousVeinDropMap.put(4007004, 30)
        mysteriousVeinDropMap.put(4007005, 30)
        mysteriousVeinDropMap.put(4007006, 30)
        mysteriousVeinDropMap.put(4007007, 30)
        mysteriousVeinDropMap.put(4023023, 50)
        mysteriousVeinDropMap.put(4023024, 10)
        mysteriousVeinDropMap.put(4020009, 20)
        mysteriousVeinDropMap.put(2048717, 5)
        mysteriousVeinDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_VEIN_START + 12, mysteriousVeinDropMap)
        // Mysterious Legendary Vein, oils 8-10
        val mysteriousLegendaryVeinDropMap = HashMap<Int, Int>()
        mysteriousLegendaryVeinDropMap.put(4011006, 40)
        mysteriousLegendaryVeinDropMap.put(4021006, 50)
        mysteriousLegendaryVeinDropMap.put(4021002, 80)
        mysteriousLegendaryVeinDropMap.put(4021007, 80)
        mysteriousLegendaryVeinDropMap.put(4005000, 95)
        mysteriousLegendaryVeinDropMap.put(4021000, 95)
        mysteriousLegendaryVeinDropMap.put(4005001, 95)
        mysteriousLegendaryVeinDropMap.put(4005003, 95)
        mysteriousLegendaryVeinDropMap.put(4011008, 50)
        mysteriousLegendaryVeinDropMap.put(4011010, 50)
        mysteriousLegendaryVeinDropMap.put(4021022, 50)
        mysteriousLegendaryVeinDropMap.put(4021021, 10)
        mysteriousLegendaryVeinDropMap.put(4007000, 30)
        mysteriousLegendaryVeinDropMap.put(4007001, 30)
        mysteriousLegendaryVeinDropMap.put(4007002, 30)
        mysteriousLegendaryVeinDropMap.put(4007003, 30)
        mysteriousLegendaryVeinDropMap.put(4007004, 30)
        mysteriousLegendaryVeinDropMap.put(4007005, 30)
        mysteriousLegendaryVeinDropMap.put(4007006, 30)
        mysteriousLegendaryVeinDropMap.put(4007007, 30)
        mysteriousLegendaryVeinDropMap.put(4023023, 50)
        mysteriousLegendaryVeinDropMap.put(4023024, 10)
        mysteriousLegendaryVeinDropMap.put(4020009, 20)
        mysteriousLegendaryVeinDropMap.put(2048717, 5)
        mysteriousLegendaryVeinDropMap.put(2048716, 15)
        gatherDrops.put(HARVEST_VEIN_START + 13, mysteriousLegendaryVeinDropMap)
    }

    /** Tutorial items cost nothing at any star. */
    @JvmStatic
    fun getEnchantmentMesoCost(equip: Equip): Long {
        if (equip.getInfo().isTutorial()) {
            return 0
        }
        val reqLevel = equip.getReqLevel()
        val chuc = equip.getChuc().toInt()
        val superior = equip.getInfo().isSuperiorEqp()
        // GMS v265: 1000 + L^3 * (S+1) / 25 below 10 stars, then 1000 + L^3 * (S+1)^2.7 / divisor; nearest 100
        val cube = Math.pow(reqLevel.toDouble(), 3.0)
        val cost = if (superior) {
            1000 + Math.pow(reqLevel.toDouble(), 3.56)
        } else if (chuc < 10) {
            1000 + cube * (chuc + 1) / 25.0
        } else {
            1000 + cube * Math.pow((chuc + 1).toDouble(), 2.7) / starForceCostDivisor(chuc)
        }
        return Math.round(cost / 100.0) * 100
    }

    @JvmStatic
    private fun starForceCostDivisor(chuc: Int): Double {
        return when (chuc) {
            10 -> 400.0
            11 -> 220.0
            12 -> 150.0
            13 -> 110.0
            14 -> 75.0
            17 -> 150.0
            18 -> 70.0
            19 -> 45.0
            21 -> 125.0
            else -> 200.0 // 15, 16, 20 and 22+
        }
    }

    @JvmStatic
    fun getEnchantmentNxCost(equip: Equip, mesoCost: Long): Long {
        if (equip.getChuc() <= 15) {
            return 0
        }
        return (mesoCost * 0.012).toLong()
    }

    @JvmStatic
    fun getVestigeRecoverCost(equip: Equip): Int {
        val level = equip.getReqLevel()
        if (level < 100) {
            return 500000
        } else if (level < 140) {
            return 1000000
        } else if (level < 150) {
            return 2000000
        } else if (level < 160) {
            return 4000000
        }
        return 11000000
    }

    /** @param alwaysSucceeds every attempt succeeds (the setting star_force_always_succeeds, read once per attempt) */
    @JvmStatic
    fun getEnchantmentSuccessRate(equip: Equip, alwaysSucceeds: Boolean): Int {
        if (alwaysSucceeds || equip.getDropStreak() >= 2) {
            return 1000
        }
        val chuc = equip.getChuc().toInt()
        val superior = equip.getInfo().isSuperiorEqp()
        val rates = if (superior) enchantSuccessRatesSuperior else enchantSuccessRates
        if (chuc < 0 || chuc >= rates.size) {
            return 0 // the superior table is shorter (15 stars)
        }
        return rates[chuc][0]
    }

    @JvmStatic
    fun getEnchantmentDestroyRate(equip: Equip, alwaysSucceeds: Boolean): Int {
        if (alwaysSucceeds || equip.getDropStreak() >= 2) {
            return 0
        }
        val chuc = equip.getChuc().toInt()
        val superior = equip.getInfo().isSuperiorEqp()
        val rates = if (superior) enchantSuccessRatesSuperior else enchantSuccessRates
        if (chuc < 0 || chuc >= rates.size) {
            return 0 // the superior table is shorter (15 stars)
        }
        if (superior) { // the table keeps the destroyed share of a failure
            return Math.round(rates[chuc][1] * (1000 - rates[chuc][0]) / 1000.0).toInt()
        }
        return rates[chuc][1]
    }

    /**
     * The one place that decides whether a failed Star Force attempt takes a star off: superior items always (above 0
     * stars); normal items only with the 25-star-era table, above 10 stars except at 15 and 20.
     */
    @JvmStatic
    fun canStarForceDrop(equip: Equip): Boolean {
        val chuc = equip.getChuc().toInt()
        if (equip.getInfo().isSuperiorEqp()) {
            return chuc > 0
        }
        return !STAR_FORCE_WIKI_2024_RATES && chuc > 10 && chuc % 5 != 0
    }
    /*
     * Star Force modes (the window's destroy-rate slider, sent as 0..3 = modes 1-4) for normal items at 15-21 stars.
     * Per star: base success (out of 1000) and the destroyed share of a failure (out of 1000) per mode, and the cost
     * multiplier per mode. The window shows success x1.05 (the former Star Catch bonus, now always on) and destroy as
     * share x (1 - shown success); mode 4 never destroys.
     */
    private val SF_MODE_SUCCESS: Array<IntArray> = arrayOf(        intArrayOf(300, 300, 300, 300), intArrayOf(300, 300, 300, 300), intArrayOf(150, 150, 150, 150), // 15-17
            intArrayOf(150, 120, 100, 80), intArrayOf(150, 120, 100, 80), intArrayOf(300, 250, 200, 150), intArrayOf(150, 120, 100, 80), // 18-21
        )

    private val SF_MODE_DESTROY_SHARE: Array<IntArray> = arrayOf(        intArrayOf(30, 20, 10, 0), intArrayOf(30, 20, 10, 0), intArrayOf(80, 50, 20, 0),
            intArrayOf(80, 50, 20, 0), intArrayOf(100, 70, 40, 0), intArrayOf(150, 100, 50, 0), intArrayOf(150, 100, 50, 0),
        )

    private val SF_MODE_COST: Array<DoubleArray> = arrayOf(
            doubleArrayOf(1.0, 1.5, 2.5, 3.0), doubleArrayOf(1.0, 2.0, 3.5, 6.5)
        )

    @JvmStatic
    private fun hasStarForceModes(equip: Equip): Boolean {
        val chuc = equip.getChuc().toInt()
        return chuc in 15..21 && !equip.getInfo().isSuperiorEqp()
    }

    /** The mode that applies: 0 outside 15-21 stars and for superior items; Safeguard at 15-17 means mode 1. */
    @JvmStatic
    fun starForceMode(equip: Equip, modeArg: Int, safeguard: Boolean): Int {
        val mode = modeArg
        if (mode <= 0 || mode > 3 || !hasStarForceModes(equip) || (safeguard && equip.canSafeguardHyperUpgrade())) {
            return 0
        }
        return mode
    }

    /** Meso cost of one attempt in a mode, Safeguard (+200%) included. */
    @JvmStatic
    fun starForceCost(equip: Equip, mode: Int, safeguard: Boolean): Long {
        val cost = getEnchantmentMesoCost(equip)
        val modeIdx = starForceMode(equip, mode, safeguard)
        if (modeIdx > 0) {
            return Math.round(cost * SF_MODE_COST[if (equip.getChuc() <= 17) 0 else 1][modeIdx])
        }
        return if (safeguard && equip.canSafeguardHyperUpgrade()) cost * 3 else cost
    }

    /** Whether Safeguard turns a destroying roll into a plain failure: it shows the same odds, the item survives. */
    @JvmStatic
    fun starForceGuarded(equip: Equip, safeguard: Boolean): Boolean {
        return safeguard && equip.canSafeguardHyperUpgrade()
    }

    /**
     * @return {success, destroyed share of a failure}, both out of 1000: what the window is sent and what a roll uses
     */
    @JvmStatic
    fun starForceChances(equip: Equip, modeArg: Int, safeguard: Boolean, alwaysSucceeds: Boolean,
                         settings: FeatureValues): IntArray {
        val success = getEnchantmentSuccessRate(equip, alwaysSucceeds)
        if (success >= 1000) {
            return intArrayOf(1000, 0)
        }
        if (hasStarForceModes(equip)) {
            val mode = starForceMode(equip, modeArg, safeguard)
            val row = equip.getChuc() - 15
            return intArrayOf(boosted(SF_MODE_SUCCESS[row][mode], 1000, settings), SF_MODE_DESTROY_SHARE[row][mode])
        }
        if (equip.getInfo().isSuperiorEqp()) {
            val chuc = equip.getChuc().toInt()
            val never = alwaysSucceeds || equip.getDropStreak() >= 2 || chuc < 0 ||
                    chuc >= enchantSuccessRatesSuperior.size
            return intArrayOf(boosted(success, 1000, settings), if (never) 0 else enchantSuccessRatesSuperior[chuc][1])
        }
        val destroy = getEnchantmentDestroyRate(equip, alwaysSucceeds)
        // luck_boost raises the success only; the destroyed share of a failure is the official one
        return intArrayOf(boosted(success, 1000, settings),
                if (destroy <= 0) 0 else Math.round(destroy * 1000.0 / (1000 - success)).toInt())
    }

    /**
     * Rolls one attempt from {@link #starForceChances}. With windowBonus (Star Force window and @enhance) the success
     * is x1.05, capped at 100%: GMS v271 removed Star Catching and applies its bonus to every attempt, and the client
     * always shows that rate (0x1421f73e0: rate x 105 / 10, out of 10,000). Destroy = share x the rest.
     *
     * @return 1 success, 2 destroyed, 0 failed
     */
    @JvmStatic
    fun rollStarForce(chances: IntArray, windowBonus: Boolean): Int {
        val shown = Math.min(10000, chances[0] * (if (windowBonus) 105L else 100L) / 10) // out of 10,000
        val destroy = (10000 - shown) * chances[1] // out of 10,000,000
        val r = java.util.concurrent.ThreadLocalRandom.current().nextLong(10_000_000L)
        return if (r < shown * 1000) 1 else if (r < shown * 1000 + destroy) 2 else 0
    }

    // Superior items, per star 1-15. Bands: 0-77, 78-87, 88-97, 98-107, 108-117, 118-127, 128-137, 138-149, 150+

    private val SUPERIOR_BAND_MIN: IntArray = intArrayOf(0, 78, 88, 98, 108, 118, 128, 138, 150)

    private val SUPERIOR_STAT: Array<IntArray> = arrayOf( // stars 1-5
            intArrayOf(1, 2, 4, 0, 0), intArrayOf(2, 3, 5, 0, 0), intArrayOf(4, 5, 7, 10, 14), intArrayOf(7, 8, 10, 13, 17), intArrayOf(9, 10, 12, 15, 19),
            intArrayOf(12, 13, 15, 18, 22), intArrayOf(14, 15, 17, 20, 24), intArrayOf(17, 18, 20, 23, 27), intArrayOf(19, 20, 22, 25, 29),
        )

    private val SUPERIOR_ATT: Array<IntArray> = arrayOf( // stars 6-15
            intArrayOf(), intArrayOf(), intArrayOf(), intArrayOf(), intArrayOf(5, 6, 7), intArrayOf(6, 7, 8, 9, 10), intArrayOf(7, 8, 9, 10, 11, 13, 15),
            intArrayOf(8, 9, 10, 11, 12, 14, 16, 18, 20, 22), intArrayOf(9, 10, 11, 12, 13, 15, 17, 19, 21, 23),
        )

    @JvmStatic
    private fun superiorBand(reqLevel: Int): Int {
        var band = 0
        while (band + 1 < SUPERIOR_BAND_MIN.size && reqLevel >= SUPERIOR_BAND_MIN[band + 1]) {
            band++
        }
        return band
    }

    @JvmStatic
    fun getStatForSuperiorEnhancement(reqLevel: Int, chuc: Short): Int {
        val row = SUPERIOR_STAT[superiorBand(reqLevel)]
        return if (chuc >= 0 && chuc < row.size) row[chuc.toInt()] else 0
    }

    @JvmStatic
    fun getAttForSuperiorEnhancement(reqLevel: Int, chuc: Short): Int {
        val row = SUPERIOR_ATT[superiorBand(reqLevel)]
        val i = chuc - 5
        return if (i >= 0 && i < row.size) row[i.toInt()] else 0
    }

    // Star Force gains for stars 16+, by level band: 128-137, 138-149, 150-159, 160-199, 200-249, 250+

    private val SF_MAIN_STAT_16_22: IntArray = intArrayOf(7, 9, 11, 13, 15, 17)

    private val SF_ARMOR_ATT: Array<IntArray> = arrayOf( // stars 16-30
            intArrayOf(7, 8, 9, 10, 11),
            intArrayOf(8, 9, 10, 11, 12, 13, 15, 17, 19, 21, 22, 23, 24, 25, 26),
            intArrayOf(9, 10, 11, 12, 13, 14, 16, 18, 20, 22, 23, 24, 25, 26, 27),
            intArrayOf(10, 11, 12, 13, 14, 15, 17, 19, 21, 23, 24, 25, 26, 27, 28),
            intArrayOf(12, 13, 14, 15, 16, 17, 19, 21, 23, 25, 26, 27, 28, 29, 30),
            intArrayOf(14, 15, 16, 17, 18, 19, 21, 23, 25, 27, 28, 29, 30, 31, 32),
        )

    // stars 16-25. 250+ and stars 26-30 have no published table: 250+ is the 200 row plus the armor gap (+2),
    // and 26-30 continue +1 per star from 25 like armor does.

    private val SF_WEAPON_ATT: Array<IntArray> = arrayOf(        intArrayOf(6, 7, 7, 8, 9),
            intArrayOf(7, 8, 8, 9, 10, 11, 12, 30, 31, 32),
            intArrayOf(8, 9, 9, 10, 11, 12, 13, 31, 32, 33),
            intArrayOf(9, 9, 10, 11, 12, 13, 14, 32, 33, 34),
            intArrayOf(13, 13, 14, 14, 15, 16, 17, 34, 35, 36),
            intArrayOf(15, 15, 16, 16, 17, 18, 19, 36, 37, 38),
        )

    @JvmStatic
    private fun starForceBand(reqLevel: Int): Int {
        return if (reqLevel <= 137) 0 else if (reqLevel <= 149) 1 else if (reqLevel <= 159) 2
        else if (reqLevel <= 199) 3 else if (reqLevel <= 249) 4 else 5
    }

    @JvmStatic
    private fun starForceAtt(table: Array<IntArray>, band: Int, star: Int): Int {
        val row = table[band]
        val i = star - 16
        if (i < 0) {
            return 0
        }
        if (i < row.size) {
            return row[i]
        }
        // past the weapon table (26-30): last listed value, +1 per star
        return if (table === SF_WEAPON_ATT && row.size == 10 && star <= 30) row[row.size - 1] + (i - row.size + 1) else 0
    }

    /** Stat gained going from {@code chuc} stars to {@code chuc + 1} (normal items). */
    @JvmStatic
    fun getEquipStatBoost(equip: Equip, es: EnchantStat, chuc: Short): Int {
        val star = chuc + 1
        val itemId = equip.getItemId()
        val weapon = ItemConstants.isWeapon(itemId) && !ItemConstants.isSecondary(itemId)
        val band = starForceBand(equip.getReqLevel() + equip.getiIncReq())
        var stat = 0
        if (es == EnchantStat.STR || es == EnchantStat.DEX || es == EnchantStat.INT || es == EnchantStat.LUK) {
            stat += if (star <= 5) 2 else if (star <= 15) 3 else if (star <= 22) SF_MAIN_STAT_16_22[band] else 0
        }
        if (star <= 15 && (es == EnchantStat.MHP || (weapon && es == EnchantStat.MMP))) {
            val noHp = ItemConstants.isGlove(itemId) || ItemConstants.isShoe(itemId)
                    || ItemConstants.isFaceAccessory(itemId) || ItemConstants.isEyeAccessory(itemId)
            if (weapon || !noHp) {
                stat += if (weapon)
                    (if (star <= 3) 5 else if (star <= 5) 10 else if (star <= 7) 15 else if (star <= 9) 20 else 25)
                else
                    (if (star <= 2) 5 else if (star <= 5) 10 else if (star <= 7) 15 else if (star <= 9) 20 else 25)
            }
        }
        if (es == EnchantStat.PAD || es == EnchantStat.MAD) {
            if (weapon) {
                val base = if (es == EnchantStat.PAD) equip.getiPad().toInt() else equip.getiMad().toInt()
                if (base > 0) {
                    stat += if (star <= 15) base / 50 + 1 else starForceAtt(SF_WEAPON_ATT, band, star)
                }
            } else if (!ItemConstants.isNoStarForceAttBadge(itemId)) { // GMS: a badge's stars add no ATT (Mapae aside)
                stat += starForceAtt(SF_ARMOR_ATT, band, star)
                if (ItemConstants.isGlove(itemId) && (star == 5 || star == 7 || star == 9 || star == 11 || star >= 13) && star <= 15) {
                    stat += 1
                }
            }
        }
        if (ItemConstants.isShoe(itemId) && (es == EnchantStat.SPEED || es == EnchantStat.JUMP) && star >= 3 && star <= 15) {
            stat += if (star <= 11) 1 else 2
        }
        return stat
    }

    @JvmStatic
    fun getEnchantmentValByChuc(equip: Equip, es: EnchantStat, chuc: Short, curAmount: Int): Int {
        val baseEquip = ItemData.getEquipInfoById(equip.getItemId())
        if (equip.isCash() || baseEquip == null || (baseEquip.getTuc() <= 0 && !ItemConstants.isTucIgnoreItem(equip.getItemId()))) {
            return 0
        }
        if (es == EnchantStat.DEF) {
            return (equip.getiPDD() * (if (ItemConstants.isOverall(equip.getItemId())) 0.10 else 0.05)).toInt()
        }
        if (!equip.getInfo().isSuperiorEqp()) {
            return getEquipStatBoost(equip, es, chuc)
        } else {
            if (es == EnchantStat.STR || es == EnchantStat.DEX || es == EnchantStat.INT || es == EnchantStat.LUK) {
                return getStatForSuperiorEnhancement(equip.getReqLevel() + equip.getiIncReq(), chuc)
            }
            if (es == EnchantStat.PAD || es == EnchantStat.MAD) {
                return getAttForSuperiorEnhancement(equip.getReqLevel() + equip.getiIncReq(), chuc)
            }
        }
        return 0
    }

    @JvmStatic
    fun getMainStatByJob(jobArg: Short): BaseStat? {
        val job = jobArg.toInt()
        return when {
            JobConstants.isJett(job) || JobConstants.isCorsair(job) || JobConstants.isWildHunter(job) ||
                    JobConstants.isMercedes(job) || JobConstants.isAngelicBuster(job) ||
                    JobConstants.isWindArcher(job) || JobConstants.isMechanic(job) ||
                    JobConstants.isAdventurerArcher(job) || JobConstants.isKain(job) || JobConstants.isMoXuan(job) ->
                BaseStat.dex
            JobConstants.isBeastTamer(job) || JobConstants.isBlazeWizard(job) || JobConstants.isBishop(job) ||
                    JobConstants.isEvan(job) || JobConstants.isIceLightning(job) || JobConstants.isFirePoison(job) ||
                    JobConstants.isAdventurerMage(job) || JobConstants.isKanna(job) || JobConstants.isKinesis(job) ||
                    JobConstants.isLuminous(job) || JobConstants.isIllium(job) || JobConstants.isBattleMage(job) ||
                    JobConstants.isLara(job) || JobConstants.isLynn(job) || JobConstants.isSiaAstelle(job) ||
                    JobConstants.isLethe(job) ->
                BaseStat.inte
            JobConstants.isAdventurerThief(job) || JobConstants.isNightLord(job) || JobConstants.isShadower(job) ||
                    JobConstants.isPhantom(job) || JobConstants.isNightWalker(job) || JobConstants.isDualBlade(job) ||
                    JobConstants.isCadena(job) || JobConstants.isHoYoung(job) || JobConstants.isKhali(job) ->
                BaseStat.luk
            JobConstants.isDemonAvenger(job) -> BaseStat.mhp
            JobConstants.isBeginnerJob(job) || JobConstants.isBuccaneer(job) ||
                    JobConstants.isAdventurerPirate(job) || JobConstants.isPinkBean(job) ||
                    JobConstants.isYeti(job) || JobConstants.isDawnWarrior(job) || JobConstants.isKaiser(job) ||
                    JobConstants.isZero(job) || JobConstants.isDemon(job) || JobConstants.isDemonSlayer(job) ||
                    JobConstants.isAran(job) || JobConstants.isCannonShooter(job) ||
                    JobConstants.isDarkKnight(job) || JobConstants.isHero(job) || JobConstants.isPaladin(job) ||
                    JobConstants.isBlaster(job) || JobConstants.isHayato(job) || JobConstants.isMihile(job) ||
                    JobConstants.isShade(job) || JobConstants.isThunderBreaker(job) ||
                    JobConstants.isAdventurerWarrior(job) || JobConstants.isArk(job) || JobConstants.isAdele(job) ||
                    JobConstants.isRen(job) || JobConstants.isErelLight(job) ->
                BaseStat.str
            else -> null
        }
    }

    @JvmStatic
    fun getItemJobByJob(jobArg: Int): ItemJob {
        val job = jobArg
        if (JobConstants.isWarriorEquipJob(job)) {
            return ItemJob.WARRIOR
        }
        if (JobConstants.isArcherEquipJob(job)) {
            return ItemJob.BOWMAN
        }
        if (JobConstants.isMageEquipJob(job)) {
            return ItemJob.MAGICIAN
        }
        if (JobConstants.isThiefEquipJob(job)) {
            return ItemJob.THIEF
        }
        return if (JobConstants.isPirateEquipJob(job)) {
            ItemJob.PIRATE
        } else {
            ItemJob.BEGINNER
        }
    }

    @JvmStatic
    fun getSecStatByMainStat(mainStat: BaseStat): BaseStat? {
        return when (mainStat) {
            BaseStat.str -> BaseStat.dex
            BaseStat.dex -> BaseStat.str
            BaseStat.inte -> BaseStat.luk
            BaseStat.luk -> BaseStat.dex
            else -> null
        }
    }

    /**
     * @return what an EXP orb's monster EXP is multiplied by: a Combo Kill orb's GMS share times the picker's EXP rate
     * (kills and orbs scale together) and the combo orb EXP rate; an Elite Champion orb's EXP is already worked out
     */
    @JvmStatic
    fun getExpOrbExpModifierById(itemID: Int, expRate: Int): Double {
        val comboOrb = expRate * ServerRates.getComboOrbExpRate()
        return when (itemID) {
            BLUE_EXP_ORB_ID -> BLUE_EXP_ORB_MULT * comboOrb
            PURPLE_EXP_ORB_ID -> PURPLE_EXP_ORB_MULT * comboOrb
            RED_EXP_ORB_ID -> RED_EXP_ORB_MULT * comboOrb
            GOLD_EXP_ORB_ID -> GOLD_EXP_ORB_MULT * comboOrb
            ELITE_CHAMPION_ORB -> 1.0
            else -> 0.0
        }
    }

    @JvmStatic
    fun getPartyExpRateByAttackersAndLeechers(attackers: Int, leechers: Int): Double {
        if (leechers == 1) {
            return 0.0 // Just 1 attacker
        }
        return if (attackers >= 3) {
            when (leechers) {
                6 -> 1.95
                5 -> 1.5
                4 -> 1.1
                else -> 0.75
            }
        } else {
            when (leechers) {
                6 -> 1.65 + attackers * 0.1
                5 -> 1.2 + attackers * 0.1
                4 -> 0.8 + attackers * 0.1
                3 -> 0.4 + attackers * 0.1
                else -> 0.15 + attackers * 0.1
            }
        }
    }

    @JvmStatic
    fun applyTax(money: Long): Long {
        // 5% global tax starting from v180ish
        return Math.round(money * 0.95)
    }

    // -1 if not in Maplerunner
    // 0 for lobby
    // N (1-50) for Maplerunner stages

    @JvmStatic
    fun getMaplerunnerField(fieldId: Int): Int {; // Forest of Tenacity prefix
        if (fieldId / 1000 != 993001) {
            return -1
        }
        return fieldId % 1000 / 10
    }

    @JvmStatic
    fun isValidName(name: String): Boolean {
        var bytes: Int = ClientText.byteLength(name)
        return bytes >= 4 && bytes <= 13 && ClientText.isNameText(name)
    }

    @JvmStatic
    fun isValidEmotion(emotion: Int): Boolean {
        return emotion >= 0 && emotion <= 10
    }

    @JvmStatic
    fun isFreeMarketField(id: Int): Boolean {; // room 1~22
        return id > 910000000 && id < 910001000
    }

    @JvmStatic
    fun slotsFromLevel(level: Short): Int {
        return 4 + (level - 200) / 5
    }

    @JvmStatic
    fun getNodeCreateShardCost(iconID: Int): Int {
        return when (iconID / 10000000) {
            1 -> 140 // Skill
            2 -> 70 // Enforcement
            3 -> 250 // Special
            else -> 0
        }
    }

    /** Etc.wz/mapleUnion.img RaidInfo/attackPower/Level: the upper level of each bracket and its multiplier. */
    private val UNION_LEVEL_TOPS: IntArray = intArrayOf(99, 139, 179, 199, 209, 219, 229, 239, 249, 259, 269, 279, 289, 299, 300)

    private val UNION_LEVEL_MULTS: DoubleArray = doubleArrayOf(0.5, 0.4, 0.7, 0.8, 1.0, 1.1, 1.15, 1.2, 1.25, 1.3, 1.35, 1.4, 1.45, 1.5, 1.55)

    /** Etc.wz/mapleUnion.img RaidInfo/attackPower/attackPower: the upper Combat Power of each bracket and its multiplier. */
    private val UNION_CP_TOPS: LongArray = longArrayOf(499999L, 999999L, 4999999L, 9999999L, 19999999L, 39999999L, 59999999L,
            79999999L, 99999999L, 124999999L, 149999999L, 174999999L, 199999999L, 249999999L, 299999999L, 349999999L,
            399999999L, 499999999L, 1999999999L
        )

    private val UNION_CP_MULTS: FloatArray = floatArrayOf(2.0f, 2.05f, 2.1f, 2.15f, 2.2f, 2.25f, 2.3f, 2.35f, 2.4f, 2.45f,
            2.5f, 2.55f, 2.6f, 2.65f, 2.7f, 2.75f, 2.8f, 2.85f, 2.9f
        )

    /** The client reads these multipliers as float32 (client 145558350); the value it multiplies with is the widened float. */
    @JvmStatic
    fun getUnionLevelMultiplierF32(level: Int): Double {
        return getUnionMultiplier(level).toFloat().toDouble()
    }

    /** Highest Combat Power the client's Legion Power table is read at (the last key; larger values are clamped to it). */
    @JvmField
    val UNION_CP_MAX: Long = UNION_CP_TOPS[UNION_CP_TOPS.size - 1]

    /** The float32 Combat Power multiplier: the first bracket whose key is >= cp, the last one above the top key. */
    @JvmStatic
    fun getUnionCpMultiplier(cp: Long): Double {
        for (i in UNION_CP_TOPS.indices) {
            if (cp <= UNION_CP_TOPS[i]) {
                return UNION_CP_MULTS[i].toDouble()
            }
        }
        return UNION_CP_MULTS[UNION_CP_MULTS.size - 1].toDouble()
    }

    /** The Star Force range of the 0.19 bracket (Etc.wz mapleUnion.img RaidInfo/attackPower/Starforce: up to 399). */
    private const val UNION_CHUC_19_FROM: Int = 380

    private const val UNION_CHUC_19_TO: Int = 399

    /** The level multiplier of a member's Legion Power, from the brackets of mapleUnion.img RaidInfo/attackPower/Level (up to 300). */
    @JvmStatic
    fun getUnionMultiplier(level: Int): Double {
        for (i in UNION_LEVEL_TOPS.indices) {
            if (level <= UNION_LEVEL_TOPS[i]) {
                return UNION_LEVEL_MULTS[i]
            }
        }
        return UNION_LEVEL_MULTS[UNION_LEVEL_MULTS.size - 1]
    }

    @JvmStatic
    fun getUnionChucMultiplier(chuc: Int): UnionChucMultiplier {
        // values for chuc 0~59
        var firstMulti = 0.10
        var secondMulti = 15.0
        var thirdMulti = 750.0
        var fourthMulti = 0.0
        if (chuc >= 60 && chuc <= 119) {
            firstMulti = 0.11
            secondMulti = 16.5
            thirdMulti = 825.0
            fourthMulti = 1250.0
        } else if (chuc >= 120 && chuc <= 179) {
            firstMulti = 0.12
            secondMulti = 18.0
            thirdMulti = 900.0
            fourthMulti = 2500.0
        } else if (chuc >= 180 && chuc <= 229) {
            firstMulti = 0.13
            secondMulti = 19.5
            thirdMulti = 975.0
            fourthMulti = 3750.0
        } else if (chuc >= 230 && chuc <= 259) {
            firstMulti = 0.14
            secondMulti = 21.0
            thirdMulti = 1050.0
            fourthMulti = 5000.0
        } else if (chuc >= 260 && chuc <= 289) {
            firstMulti = 0.15
            secondMulti = 22.5
            thirdMulti = 1125.0
            fourthMulti = 6250.0
        } else if (chuc >= 290 && chuc <= 319) {
            firstMulti = 0.16
            secondMulti = 24.0
            thirdMulti = 1200.0
            fourthMulti = 7500.0
        } else if (chuc >= 320 && chuc <= 349) {
            firstMulti = 0.17
            secondMulti = 25.5
            thirdMulti = 1275.0
            fourthMulti = 8750.0
        } else if (chuc >= 350 && chuc <= 379) {
            firstMulti = 0.18
            secondMulti = 27.0
            thirdMulti = 1350.0
            fourthMulti = 10000.0
        } else if (chuc >= UNION_CHUC_19_FROM && chuc <= UNION_CHUC_19_TO) {
            firstMulti = 0.19
            secondMulti = 28.5
            thirdMulti = 1425.0
            fourthMulti = 11250.0
        } else if (chuc >= 400) {
            firstMulti = 0.2
            secondMulti = 30.0
            thirdMulti = 1500.0
            fourthMulti = 12500.0
        }
        return UnionChucMultiplier(firstMulti, secondMulti, thirdMulti, fourthMulti)
    }

    @JvmStatic
    fun calcAuctionCost(unitPrice: Long, quant: Int): Long {
        val price = unitPrice + quant
        return (AUCTION_DEPOSIT_AMOUNT + price * 0.05).toLong()
    }

    @JvmStatic
    fun getStarForceMultiplier(perc: Int, diff: Int): Int {
        if (perc <= 9) {
            return -100
        } else if (perc <= 29) {
            return -90
        } else if (perc <= 49) {
            return -70
        } else if (perc <= 69) {
            return -50
        } else if (perc <= 99) {
            return -30
        } else if (perc == 100) {
            return 0
        }
        return Math.min(20, diff)
    }

    @JvmStatic
    fun getArcaneForceMultiplier(perc: Int): Int {
        if (perc <= 9) {
            return -90
        } else if (perc <= 29) {
            return -70
        } else if (perc <= 49) {
            return -40
        } else if (perc <= 69) {
            return -30
        } else if (perc <= 99) {
            return -20
        } else if (perc <= 109) {
            return 0
        } else if (perc <= 129) {
            return 10
        } else if (perc <= 149) {
            return 30
        }
        return 50
    }

    @JvmStatic
    fun getHpMpPerLevel(job: Short): IntArray {
        if (JobConstants.isLethe(job.toInt())) {
            return intArrayOf(LETHE_HP_PER_LEVEL, LETHE_MP_PER_LEVEL)
        }
        val mainStat = GameConstants.getMainStatByJob(job)
        var hp = HP_PER_LEVEL
        var mp = MP_PER_LEVEL
        if (mainStat == BaseStat.str) {
            hp = (hp * STR_HP_MULT).toInt()
            mp = (mp * STR_MP_MULT).toInt()
        } else if (mainStat == BaseStat.inte) {
            hp = (hp * INT_HP_MULT).toInt()
            mp = (mp * INT_MP_MULT).toInt()
        }
        return intArrayOf(hp, mp)
    }

    @JvmStatic
    fun getRandomHarvestReactorsByLevel(averageMobLevel: Int, herb: Boolean): Set<Int> {
        val possibleReactors = HashSet<Int>()
        if (herb) {
            if (averageMobLevel >= MIN_LEVEL_FOR_HIGH_LEVEL_HARVESTING) {
                possibleReactors.add(100011)
                possibleReactors.add(100012)
                possibleReactors.add(100013)
            } else {
                possibleReactors.add(100000)
                possibleReactors.add(100001)
                possibleReactors.add(100002)
                possibleReactors.add(100003)
                possibleReactors.add(100004)
                possibleReactors.add(100005)
                possibleReactors.add(100006)
                possibleReactors.add(100007)
                possibleReactors.add(100008)
                possibleReactors.add(100009)
            }
        } else {
            if (averageMobLevel >= MIN_LEVEL_FOR_HIGH_LEVEL_HARVESTING) {
                possibleReactors.add(200011)
                possibleReactors.add(200012)
                possibleReactors.add(200013)
            } else {
                possibleReactors.add(200000)
                possibleReactors.add(200001)
                possibleReactors.add(200002)
                possibleReactors.add(200003)
                possibleReactors.add(200004)
                possibleReactors.add(200005)
                possibleReactors.add(200006)
                possibleReactors.add(200007)
                possibleReactors.add(200008)
                possibleReactors.add(200009)
            }
        }
        return possibleReactors
    }

    @JvmStatic
    fun getRequiredMakingSkillForExtraction(reqLevel: Int): Int {
        if (reqLevel <= 50) {
            return 1
        } else if (reqLevel <= 70) {
            return 2
        } else if (reqLevel <= 90) {
            return 3
        } else if (reqLevel <= 110) {
            return 4
        } else if (reqLevel <= 130) {
            return 5
        } else {
            return 6
        }
    }

    @JvmStatic
    fun getExtractionReward(reqLevel: Int): Int {
        if (reqLevel <= 60) {
            return 4021013
        } else if (reqLevel <= 90) {
            return 4021014
        } else if (reqLevel <= 120) {
            return 4021015
        } else {
            return 4021016
        }
    }

    @JvmStatic
    fun getTraitExpByMakingSkillLevel(level: Int): Int {
        return 2 + level * 5
    }

    @JvmStatic
    fun getNonCombatLevelByExp(nonCombatExp: Short): Int {
        var total = 0
        var expReq = 20.0 // for level 0 -> 1
        for (level in 0 until 100) {
            total += expReq.toInt()
            if (nonCombatExp < total) {
                return level
            }
            expReq *= getNonCombatLevelMultiplier(level)
        }
        return 100 // max
    }

    @JvmStatic
    private fun getNonCombatLevelMultiplier(level: Int): Double {
        if (level >= 0 && level < 10) {
            return 1.3
        } else if (level < 20) {
            return 1.1
        } else if (level < 30) {
            return 1.03
        } else if (level < 70) {
            return 1.015
        } else {
            return 1.003
        }
    }

    /**
     * Rank-up chances (%) of an Inner Ability reset by current rank, {honor, miracle}:
     * resources/data/inner-ability-rank-up.tsv. GMS raised the rank once in 63 Honor EXP resets at Epic and once in
     * 123 at Unique, and never lowered it.
     */
    private val CHAR_POT_RANK_UP: Supplier<Array<IntArray>> =
            DataTable.cached("inner-ability-rank-up") { t ->
                val chances = Array(CharPotGrade.entries.size) { IntArray(2) }
                for (r in t.rows()) {
                    chances[CharPotGrade.valueOf(r.str("rank")).ordinal] = intArrayOf(r.i("honor"), r.i("miracle"))
                }
                chances
            }

    /**
     * Chance (%) that resetting Inner Ability with Honor EXP in the Ability window raises its rank, by the current
     * rank. Locked lines don't change it.
     */
    @JvmStatic
    fun getCharPotRankUpChance(current: CharPotGrade?): Int {
        return if (current == null) 0 else CHAR_POT_RANK_UP.get()[current.ordinal][0]
    }

    /** Chance (%) that a Miracle Circulator raises the Inner Ability rank, by the current rank. */
    @JvmStatic
    fun getCharPotMiracleRankUpChance(current: CharPotGrade?): Int {
        return if (current == null) 0 else CHAR_POT_RANK_UP.get()[current.ordinal][1]
    }

    /**
     * Honor EXP a reset costs in the Inner Ability window, by rank (Rare .. Legendary) and locked lines (0-2):
     * resources/data/inner-ability-honor-cost.tsv, the values of Etc.wz InnerAbility.img/OptionRequirePoint. GMS
     * charges the same (198 resets: Epic, Unique and Legendary, the last also with one line locked).
     */
    private val CHAR_POT_REQUIRE_POINT: Supplier<List<IntArray>> =
            DataTable.cached("inner-ability-honor-cost") { t ->
                val costs = arrayOfNulls<IntArray>(CharPotGrade.entries.size)
                for (r in t.rows()) {
                    costs[CharPotGrade.valueOf(r.str("rank")).ordinal] =
                            intArrayOf(r.i("lock0"), r.i("lock1"), r.i("lock2"))
                }
                costs.filterNotNull()
            }

    @JvmStatic
    private fun charPotRequirePoint(grade: CharPotGrade?, lockedLines: Int): Int {
        val row = CHAR_POT_REQUIRE_POINT.get()[grade?.ordinal ?: 0]
        return row[Math.max(0, Math.min(lockedLines, row.size - 1))]
    }

    /** @return the Honor EXP a reset with no locked line costs at this rank */
    @JvmStatic
    fun getCharPotResetCost(value: CharPotGrade?): Int {
        return charPotRequirePoint(value, 0)
    }

    /** @return the Honor EXP locking this many lines adds to {@link #getCharPotResetCost} at this rank */
    @JvmStatic
    fun getCharPotLockCost(size: Int, gradeVal: CharPotGrade?): Int {
        return charPotRequirePoint(gradeVal, size) - charPotRequirePoint(gradeVal, 0)
    }

    class UnionChucMultiplier(
            @JvmField val firstMulti: Double,
            @JvmField val secondMulti: Double,
            @JvmField val thirdMulti: Double,
            @JvmField val fourthMulti: Double) {
    }

    @JvmStatic
    fun getDamageBonusFromLevelDifference(charLevel: Int, mobLevel: Int): Double {
        var mult = 0.0
        var diff = charLevel - mobLevel
        if (diff >= 0) {
            diff = Math.min(diff, 5) // max 5 * 2% extra
            mult = (10 + (diff * 2)).toDouble()
        } else if (diff < 0 && diff >= -5) {
            // can do calc based on diff, but needs some rounding, so just to a switch
            when (diff) {
                -1 -> mult = 1.08 * 0.98
                -2 -> mult = 1.06 * 0.95
                -3 -> mult = 1.04 * 0.93
                -4 -> mult = 1.02 * 0.9
                -5 -> mult = 1.0 * 0.88
            }
            mult -= 1
            mult *= 100
        } else {
            // diff < 5, max out at 40 diff (=100% damage reduction)
            diff = Math.max(-40, diff)
            mult = Math.round(-15 - (-2.5 * (diff + 6))).toDouble()
        }
        return mult / 100
    }

    @JvmStatic
    fun getGatherDrops(reactorId: Int): Set<Int> {
        if (!gatherDrops.containsKey(reactorId)) {
            return HashSet()
        }
        val drops = HashSet<Int>()
        for ((item, chance) in gatherDrops[reactorId]!!) {
            if (Util.succeedProp(chance)) {
                drops.add(item)
            }
        }
        return drops
    }

    @JvmStatic
    fun isEmoticon(id: Int): Boolean {
        return (id >= 10080001 && id <= 10080010) ||
                (id >= 10090001 && id <= 10090004) ||
                (id >= 10100001 && id <= 10100006) ||
                (id >= 10110001 && id <= 10110004) ||
                (id >= 10120001 && id <= 10120004)
    }

    // content rates moved here from their helpers (this server's values)

    /** @enhance best mode: Spell Trace cost multiplier of the best scroll */
    const val AUTO_ENHANCE_BEST_SCROLL_COST_MULTIPLIER: Int = 5

    /** Nihal trade: Masarayu buys anything at this share of the tier price */
    const val NIHAL_MERCIFUL_BUY_RATE: Double = 0.7

    /** Nihal trade: Moon Bunny sells a few goods at this share of the tier price */
    const val NIHAL_DISCOUNT_SELL_RATE: Double = 0.85

    /** Christmas encyclopedia volume drop, out of 10,000 per monster near your level */
    const val CHRISTMAS_VOLUME_CHANCE: Int = 400

    /** Halloween: % of Elite Bosses that are pumpkins */
    const val HALLOWEEN_ELITE_PUMPKIN_CHANCE: Int = 35

    /** Halloween ticket piece drop, out of 10,000 per monster near your level */
    const val HALLOWEEN_TICKET_PIECE_CHANCE: Int = 150

    /** Elite Champion orbs: EXP as a multiple of the field's lowest monster EXP */
    const val ELITE_CHAMPION_ORB_EXP_MULTIPLIER: Int = 15

    /** Piggy Bar: EXP for a win, as a share of the level's EXP */
    const val PIGGY_BAR_WIN_EXP_RATE: Double = 0.03

    /** Piggy Bar: EXP for a loss, as a share of the level's EXP */
    const val PIGGY_BAR_LOSE_EXP_RATE: Double = 0.01

    /** Mirror Dungeon: clear EXP as a share of the level's EXP */
    const val MIRROR_DUNGEON_CLEAR_EXP_RATE: Double = 0.05

    /** Moon Bunny PQ: % chance a monster drops a Primrose Seed */
    const val MOON_BUNNY_PRIMROSE_SEED_CHANCE: Int = 80

    /** Lord Pirate PQ: % chance of a tier mark */
    const val LORD_PIRATE_TIER_MARK_CHANCE: Int = 60
}