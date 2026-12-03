package net.swordie.ms.constants

import net.swordie.ms.Server
import net.swordie.ms.ServerConstants
import net.swordie.ms.ServerSettings
import net.swordie.ms.client.Account
import net.swordie.ms.client.Client
import net.swordie.ms.client.character.BeautyAlbum
import net.swordie.ms.client.character.BurningModule
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.GoldenLeafModule
import net.swordie.ms.client.character.MaxSlotsModule
import net.swordie.ms.client.character.hexa.HexaEffects
import net.swordie.ms.client.character.items.Inventory
import net.swordie.ms.enums.WorldId
import net.swordie.ms.eventlist.RewardDisplaySender
import net.swordie.ms.life.drop.CubeDrops
import net.swordie.ms.life.drop.EquipCatalogDrops
import net.swordie.ms.life.drop.HomeFurnishingDrops
import net.swordie.ms.util.ResetClock
import net.swordie.ms.world.Channel
import net.swordie.ms.world.WorldType
import net.swordie.ms.world.eventlist.RunEntries
import net.swordie.ms.world.field.Field
import net.swordie.ms.world.field.instance.Instance
import net.swordie.ms.world.settings.WorldFeatureService
import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.sql.Connection
import java.sql.SQLException
import java.time.ZoneId
import java.util.Collections
import java.util.EnumMap
import java.util.EnumSet
import java.util.LinkedHashMap
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Quality-of-life switches. A setting missing from its table uses its default, so the defaults below are the server's
 * normal behaviour.
 *
 * Each world has its own game settings, from the installed [WorldFeatureService], read through the world of whatever
 * owns the read: [forWorld], [forAccount], [forCharacter] or [forField]. There is no server-wide value of a world
 * setting.
 *
 * The server-wide settings (scope SERVER) are saved in the server_features table and read with [getInt], [get] and the
 * others: they come from an immutable snapshot, so they never touch the database or take a lock. [reload] reads the
 * table again and swaps the snapshot; settings marked "needs restart" keep the value they had when the server started.
 * The table's rows for world settings are what each world was set up from on the first start after the upgrade
 * (`WorldFeatureBootstrap`); they no longer change any world.
 *
 * Static initialization here stays trivial on purpose: nothing below can throw while the class loads.
 */
object ServerFeatures {

    private val log = LogManager.getLogger()

    const val TABLE = "server_features"
    const val LOG_TABLE = "server_feature_log"

    enum class Scope {
        SERVER, WORLD
    }

    enum class Type {
        BOOL, INT, CHOICE,

        /** a time zone id (IANA, e.g. America/Los_Angeles); choices are suggestions, any valid zone is accepted */
        ZONE
    }

    /** The groups the admin page shows, in this order. */
    enum class Category(private val label: String) {
        DROPS("Drops and rates"),
        MONSTERS("Monsters"),
        POWER("Power items"),
        BOSS_REWARDS("Boss rewards"),
        LOOT("Loot and QoL"),
        CLASSES("Classes and skills"),
        QUESTS("Quests and story"),
        RESETS("Daily and weekly resets"),
        SHOPS("Shops"),
        SERVICES("Menu services"),
        COMMANDS("Player commands"),
        ACCOUNTS("Accounts and characters"),
        EVENTS("Events"),
        BOTS("Bots"),
        SERVER("Server"),
        ;

        fun getLabel(): String = label
    }

    /** Winter Countdown's defaults for a world that hasn't set its own */
    internal object WinterDefaults {
        /** Maple Points a Winter Pass use costs (no GMS source: the Event List package's price) */
        const val PASS_PRICE = 3000

        /** the kills the window's "2,000 enemies" names */
        const val KILLS_PER_FILL = 2000
    }

    /** The choices of [Feature.EPIC_DUNGEON_RUNS] */
    class EpicDungeonRuns private constructor() {
        companion object {
            /** two clears a week per account, one dungeon per character (Thursday reset) */
            const val OFFICIAL = "official"

            /** every character clears each Epic Dungeon once a week */
            const val PER_CHARACTER = "per_character"

            /** a run starts over as soon as its clear reward is claimed */
            const val UNLIMITED = "unlimited"
        }
    }

    /** The choices of [Feature.SUNNY_SUNDAY] */
    class SunnySundayMode private constructor() {
        companion object {
            const val SUNDAYS = "sundays"
            const val ON = "on"
            const val OFF = "off"
        }
    }

    enum class Feature(
            val key: String,
            private val category: Category,
            val scope: Scope,
            val label: String,
            private val description: String,
            val type: Type,
            /** Text form of the default: "1"/"0" for switches, a number, or one of [choices]. */
            private val defaultText: String,
            private val min: Int,
            private val max: Int,
            choices: Array<String>?,
            /** Names the page shows for the choices (same order as [choices]); empty: the choices themselves. */
            choiceLabels: Array<String>?,
            private val restartRequired: Boolean
        ) {
        HEROIC_FAMILIAR_OFFICIAL_LIKE("heroic_familiar_official_like", Category.ACCOUNTS, Scope.WORLD,
                "Official-like Familiar progression (Heroic)",
                "Opt in to manual card registration, familiar leveling, badge-based summon slots, a daily summon gauge and rank-up chances with guarantees. Existing familiars, levels and unlocked slots are kept. Familiar conveniences remain the default in every preset; card drops and potential weights are unchanged.",
                false, false),
        HEROIC_ARTIFACT_STARTING_POINTS("heroic_artifact_starting_points", Category.ACCOUNTS, Scope.WORLD,
                "Starting Legion Artifact points (Heroic)",
                "Points when a Heroic world account first unlocks Legion Artifact. Official default: 0; the first-login mission separately awards 100. Changes apply to newly unlocked accounts only; existing balances are kept. Maximum 10,100 is the level 1 point cap.",
                0, 0, 10100, false),
        FAMILIAR_SUMMON_GAUGE("familiar_summon_gauge", Category.ACCOUNTS, Scope.WORLD, "Familiar Summon Gauge drains",
                "As on GMS, summoned Familiars use up the Summon Gauge (about 14 a minute for three familiars, less with more DEF) and go back when it is empty; it refills at the daily reset or with Familiar Essence. Off: the gauge stays full. Only matters while Official-like Familiar progression (Heroic) is off: with that on, the gauge always drains.",
                true, false),
        AUTO_LOOT("auto_loot", Category.LOOT, Scope.WORLD, "Auto-loot (normal monsters)",
                "Items and mesos from normal monsters go straight into the inventories of the players who fought them, instead of dropping on the ground.",
                GameConstants.AUTO_LOOT, false),
        AUTO_LOOT_BOSS("auto_loot_boss", Category.LOOT, Scope.WORLD, "Auto-loot (bosses)",
                "Boss loot is shared out straight into the inventories of the players who fought the boss; whatever doesn't fit stays on the ground.",
                GameConstants.AUTO_LOOT_BOSS_DROPS, false),
        SILENT_LOOT("silent_loot", Category.LOOT, Scope.WORLD, "Silent auto-loot",
                "Auto-looted items skip the falling and flying animations, so busy maps lag less. Only matters while Auto-loot (normal monsters) or Auto-loot (bosses) is on.",
                GameConstants.SILENT_AUTO_LOOT, false),
        ITEM_VAC("item_vac", Category.LOOT, Scope.WORLD, "Item vac",
                "Players holding the item vac item (4030003) pull up the drops on their map every few seconds while they hunt. Loot that Auto-loot (normal monsters) or Auto-loot (bosses) hands out never reaches the ground, so while those are on the vac only picks up what didn't fit.",
                true, false),
        EQUIP_DROPS_FOR_KILLER_ONLY("equip_drops_for_killer_only", Category.LOOT, Scope.WORLD, "Equips for your class only",
                "Monsters only drop equips that the killer or a party member on the map can use (class, weapon type and gender).",
                GameConstants.EQUIP_DROPS_FOR_KILLER_ONLY, false),
        NO_GENERIC_SCROLL_DROPS("no_generic_scroll_drops", Category.LOOT, Scope.WORLD, "No common scroll drops",
                "Monsters don't drop the ordinary equipment scrolls (like \"Scroll for Earring for DEX\"); special scrolls still drop.",
                GameConstants.NO_GENERIC_SCROLL_DROPS, false),
        NO_RECIPE_DROPS("no_recipe_drops", Category.LOOT, Scope.WORLD, "No recipe drops",
                "Monsters never drop crafting recipes or the boxes that give random ones.",
                GameConstants.NO_RECIPE_DROPS, false),
        QUEST_DROPS_ONLY_WHILE_NEEDED("quest_drops_only_while_needed", Category.LOOT, Scope.WORLD, "Quest items only while needed",
                "Quest items only drop for players who still need more of them for a quest they're doing.",
                GameConstants.QUEST_DROPS_ONLY_WHILE_NEEDED, false),
        BOSS_UI_IGNORE_QUESTS("boss_ui_ignore_quests", Category.QUESTS, Scope.WORLD, "Boss window skips prerequisite quests",
                "Every teleport button in the boss window and every boss entry work without the boss's story quests (GMS v272 already drops them for the bosses before Arcane River except Root Abyss and Gollux, so this adds the Arcane River bosses and later, Root Abyss and Gollux), and the Tallahart story can be skipped (GMS leaves it out). The window's buttons change for a player after they log in again or change channel.",
                GameConstants.BOSS_UI_IGNORE_QUEST_REQUIREMENTS, false),
        BOSS_COOLDOWNS("boss_cooldowns", Category.RESETS, Scope.WORLD, "Boss cooldowns",
                "Bosses can only be entered again after their usual waiting time. Off: any boss can be entered again right away. Counts from the next entry or clear.",
                GameConstants.BOSS_COOLDOWNS, false),
        FREE_ENHANCE("free_enhance", Category.POWER, Scope.WORLD, "Free @enhance",
                "Scrolling, Star Force and adding potentials with @enhance cost nothing (no Spell Traces or mesos). Only matters while @enhance helper is on.",
                GameConstants.AUTO_ENHANCE_FREE, false),
        SCROLLS_ALWAYS_SUCCEED("scrolls_always_succeed", Category.POWER, Scope.WORLD, "Scrolls always succeed",
                "Every scroll, Spell Trace, potential scroll and mastery book works, and cursed scrolls never destroy items. Off: each uses its own success chance, as on the official servers, and so do @enhance's scrolls (bots excepted).",
                GameConstants.SCROLLS_ALWAYS_SUCCEED, false),
        STAR_FORCE_ALWAYS_SUCCEEDS("star_force_always_succeeds", Category.POWER, Scope.WORLD, "Star Force always succeeds",
                "Every Star Force attempt (and Equipment Enhancement Scroll) adds a star and never destroys the item. Off: the official success, drop and destroy chances, also for @enhance, which then makes one attempt per star it shows (bots excepted).",
                true, false),
        STAR_FORCE_BLUE_MAX_STARS("star_force_blue_max_stars", Category.POWER, Scope.WORLD, "Blue stars at max Star Force",
                "An item at its most stars (30 on most gear) shows them blue, the colour of Amazing Enhancement stars. Off: they stay yellow, as on the official servers. A character's items change at their next login, or when an item's stars change.",
                false, false),
        PRIME_LINE_CHANCE("prime_line_chance", Category.POWER, Scope.WORLD, "Prime line chance (%)",
                "Chance for each potential line after the first to be of the item's own rank. 0 = each cube's official chance (Red Cube 10% for the 2nd line and 1% for the 3rd, Black Cube 20% and 5%).",
                0, 0, 100, false),
        LUCK_BOOST("luck_boost", Category.POWER, Scope.WORLD, "Luck boost (%)",
                "Multiplies the odds of every random power gain, in percent of the official odds: potential ranks on drops, cube and meso reset rank-ups, higher flame tiers, Star Force, scroll, Spell Trace, potential scroll and mastery book success, Inner Ability and familiar rank-ups. 200 = double the official odds (capped at 100%); 100 = official. Star Force's destroy share of a failure stays the same, so destroys get rarer. Scrolls always succeed and Star Force always succeeds override it for the parts they cover.",
                100, 100, 1000, false),

        SWORDIE_COINS("swordie_coins", Category.SHOPS, Scope.WORLD, "Swordie Coins and the coin shop",
                "Players earn Swordie Coins (first weekly clear of each boss, level 200/250/260/270, Maple Achievements, Daily Gift days 1 and 15, rebirths, Polo's and Fritto's bounty games) and spend them in the Swordie Coin Shop (@shop): cosmetics, bags and capped time-savers. Off: no coins are given and the shop is closed; coins players have are kept.",
                true, false),
        REMOTE_SHOPS("remote_shops", Category.SERVICES, Scope.WORLD, "Shops in @menu",
                "The shops in @menu > Shops open from anywhere. Off: the shops that have an NPC in town (Regular Shop: Collector at the Free Market entrance; Android Shop: Lauren in Henesys; crafted goods: Gere in Ardentmill) are left out of the list; the Legion shop stays, as it has no town NPC.",
                true, false),
        REMOTE_SELL("remote_sell", Category.SERVICES, Scope.WORLD, "Sell items from anywhere (@sell)",
                "Players can sell items from anywhere with @sell or @menu. Off: they sell at a shop, or to Miss Richfield at the Free Market entrance.",
                true, false),
        REMOTE_ARI("remote_ari", Category.SERVICES, Scope.WORLD, "Ari from anywhere",
                "Ari's shop (NX chairs, damage skins, megaphones) opens from @menu. Off: players visit Ari at the Free Market entrance.",
                true, false),
        REMOTE_PETS("remote_pets", Category.SERVICES, Scope.WORLD, "Pet package in @menu",
                "Players can buy the pet package (a pet with every pet skill) from @menu > Shops. Off: it isn't sold; pets that were already bought are kept.",
                true, false),
        REMOTE_STORAGE("remote_storage", Category.SERVICES, Scope.WORLD, "Storage from anywhere (@storage)",
                "Players can open their storage from anywhere with @storage or @menu. Off: they use a storage keeper in town.",
                true, false),
        REMOTE_ENHANCE("remote_enhance", Category.SERVICES, Scope.WORLD, "@enhance helper",
                "@enhance scrolls, Star Forces, adds potentials to and cubes worn gear in one menu. Off: players use scrolls, cubes and the Star Force window themselves; gear already enhanced keeps everything.",
                true, false),
        REMOTE_OPTIMIZE("remote_optimize", Category.SERVICES, Scope.WORLD, "@optimize helper",
                "@optimize puts on the best gear and sets up potentials, flames, Hyper Stats and Boost Nodes for the player. Off: players do this themselves; nothing they have is changed.",
                true, false),
        REMOTE_VMATRIX("remote_vmatrix", Category.SERVICES, Scope.WORLD, "V Matrix helper from anywhere (@vmatrix)",
                "Archelle's V Matrix helper (equip your best Boost Nodes, clear level 1 nodes) opens from anywhere. Off: players talk to Archelle in Nameless Town; the game's own V Matrix window still works.",
                true, false),
        REMOTE_REBIRTH("remote_rebirth", Category.SERVICES, Scope.WORLD, "Rebirth from anywhere (@rebirth)",
                "Players can open the rebirth choices from anywhere with @rebirth or @menu. Off: they talk to Lawry in Reverse City (Subway Tunnel Refuge); rebirths already done are kept. Only matters while Rebirth is on.",
                true, false),
        REMOTE_BOSS_ENTRY("remote_boss_entry", Category.SERVICES, Scope.WORLD, "Boss entrances in @menu",
                "@menu > Bosses > Boss entrances teleports players to any boss's entrance (and opens Seren's and Princess Sakuno's entry) from anywhere. Off: players travel to the entrances themselves.",
                true, false),

        CMD_GO("cmd_go", Category.COMMANDS, Scope.WORLD, "@go", "Players can type @go <town> to travel to a town.", true, false),
        CMD_GEAR("cmd_gear", Category.COMMANDS, Scope.WORLD, "@gear and @upgrades",
                "Players can type @gear (empty slots and where to farm them) and @upgrades (equip better gear they carry).",
                true, false),
        CMD_JOINGUILD("cmd_joinguild", Category.COMMANDS, Scope.WORLD, "@joinguild", "Players can type @joinguild <name> to join a guild without an invitation.", true, false),
        CMD_TRANSMOG("cmd_transmog", Category.COMMANDS, Scope.WORLD, "@transmog", "Players can type @transmog to open transmog.", true, false),

        JOB_PATHS("job_paths", Category.CLASSES, Scope.WORLD, "Job paths (@job)",
                "@job is the way to advance automatically: from level 10 a beginner picks any class with @job, and each job advancement (5th job included) then comes by itself at its level. Characters without a job path advance through their class's job quests and the 5th job questline, as on the official servers. Off: no new job paths, and @job says so (characters that already have one, reborn characters and bots keep theirs).",
                true, false),
        REBIRTH("rebirth", Category.CLASSES, Scope.WORLD, "Rebirth",
                "Characters of level " + GameConstants.REBIRTH_MIN_LEVEL + " and up can be reborn: back to level " + GameConstants.JOB_PATH_MIN_LEVEL + " as a Beginner with their skills, to choose any class again (Lawry in Reverse City, @rebirth or @menu). Off: no one can be reborn, and Lawry, @rebirth and @menu say so; characters already reborn keep their rebirths and everything they carried over.",
                true, false),
        HYPER_SP_EVERY_PASSIVE("hyper_sp_every_passive", Category.CLASSES, Scope.WORLD, "Hyper Skill points after 200",
                "Passive Hyper Skill points at levels 140, 155, 170, 185, 200, 215, 230, 245 and 255: one for each of a class's 9 passive Hyper Skills, so a character can learn them all (made for rebirths). Off: GMS's 5 points, at 140, 150, 165, 180 and 190.",
                false, false),
        TOGGLE_SKILLS_KEPT("toggle_skills_kept", Category.CLASSES, Scope.WORLD, "Toggle skills kept between logins",
                "Toggle skills that were on at logout (auras, mechs, modes such as Quiver Cartridge's arrowheads) are on again at the next login, cast the same way the skill key casts them, as on GMS. Off: they start off after a login.",
                true, false),
        ARCANE_SKIP("arcane_skip", Category.QUESTS, Scope.WORLD, "Arcane River story skip",
                "5th job characters can skip the Arcane River storylines (Chief Legato and Spiegelmann offer it, and talking to them any time). Off: no offers and no skipping; stories already skipped stay skipped.",
                true, false),
        ARCANE_WEEKLY_MINIGAMES("arcane_weekly_minigames", Category.RESETS, Scope.WORLD, "Arcane River weekly minigames",
                "Erda Spectrum (Vanishing Journey), Hungry Muto (Chu Chu Island), Midnight Chaser (Lachelein), Spirit Savior (Arcana), Ranheim Defense (Morass) and Esfera Guardian (Esfera) are open at their NPCs, with their instant clears. Off: the NPCs say the minigame isn't open.",
                true, false),
        ARCANE_SKIP_SYMBOLS("arcane_skip_symbols", Category.QUESTS, Scope.WORLD, "Arcane Symbols from the skip",
                "Skipping an Arcane River story also gives that area's Arcane Symbol. Off: the skip completes the quests only. Only matters while Arcane River story skip is on.",
                true, false),
        SIXTH_JOB_QUESTLINE("sixth_job_questline", Category.QUESTS, Scope.WORLD, "6th job questline",
                "At level 260, with the 5th job and [Convergence] True Form done, the 6th job is earned through the [6th Job] quests in the Erda Torrent (the Maple Administrator takes you there). Characters on a job path get it at level 260 after the 5th. Off: everyone gets it at level 260 after the 5th.",
                true, false),
        CUSTOM_EXP_CURVE("custom_exp_curve", Category.DROPS, Scope.WORLD, "Gentler EXP curve after 200",
                "From level 200 each level takes only a little longer than the last, instead of the official jumps at 210, 220, ... 250. Takes effect at the next server start.",
                GameConstants.CUSTOM_EXP_CURVE, true),

        NEXT_HELPER("next_helper", Category.ACCOUNTS, Scope.WORLD, "\"What should I do next?\" (@next)",
                "@next and the top of @menu suggest the character's next useful steps, each one click away.",
                true, false),
        SPROUT_BONUS("sprout_bonus", Category.DROPS, Scope.WORLD, "Sprout party EXP bonus",
                "Party members hunting with a new account's character below level 100 get up to +30% EXP, and so does the new character.",
                true, false),
        RESTED_EXP("rested_exp", Category.DROPS, Scope.WORLD, "Rested EXP",
                "Time spent logged out builds bonus EXP (doubled hunting EXP until it's used), up to one level's worth after a day away. Off: no rested EXP is built or used; what a character has saved stays for later.",
                true, false),
        ONBOARDING_TIPS("onboarding_tips", Category.ACCOUNTS, Scope.WORLD, "Welcome messages and tips",
                "A welcome on a character's first login, a welcome box in its first town and a tip at a few levels. The new player guide in @menu stays either way.",
                GameConstants.ONBOARDING_TIPS, false),
        BURNING("burning", Category.ACCOUNTS, Scope.WORLD, "Burning characters",
                "Hyper Burning MAX (each level up from 10 gives 4 more levels until 260) and Burning Beyond (+1 per level up from 260 to 280), up to " + BurningModule.MAX_BURNING_PER_ACCOUNT + " characters at once per account. Each account starts with the free amounts below, and events can give more. The character select Burning button, @menu > My character and @burning offer it, and a Burning character can end its Burning early (@burning end). Off: no new Burning characters, and @burning says so; existing ones keep burning and can still end it.",
                true, false),
        BURNING_FREE_HYPER("burning_free_hyper", Category.ACCOUNTS, Scope.WORLD, "Free Hyper Burns",
                "How many Hyper Burns each account can start for free, for its lifetime. Events can give more. Default 2. Only matters while Burning characters is on.",
                2, 0, 100, false),
        BURNING_FREE_BEYOND("burning_free_beyond", Category.ACCOUNTS, Scope.WORLD, "Free Burning Beyonds",
                "How many Burning Beyonds each account can start for free, for its lifetime. Events can give more. Default 1. Only matters while Burning characters is on.",
                1, 0, 100, false),
        BURNING_SKILLS("burning_skills", Category.ACCOUNTS, Scope.WORLD, "Burning flame stats",
                "As on GMS v272: a character holds the Hyper Burning MAX passive while it burns to 260 and the Burning Beyond passive after that (All Stats +30, Attack and Magic ATT +30, Boss Damage +20%, Ignore Defense +20%, Max HP/MP +1,500, Bonus EXP +20%, Arcane Power +100; Beyond also Sacred Power +100). The passive goes when the Burning ends. Off: Burning gives levels only. Only matters for Burning characters (characters that already burn keep burning while Burning characters is off).",
                false, false),
        HYPER_BLINK("hyper_blink", Category.ACCOUNTS, Scope.WORLD, "Hyper Blink EXP",
                "As on GMS v272: a Hyper Burning MAX character holds Hyper Blink: Spiegelette's Spirit (EXP obtained +5,000%) from level 200 until level 260. GMS ran it until 2027-02-09. Off: no Hyper Blink. Only matters for Burning characters.",
                false, false),
        BURNING_LEVEL_REWARDS("burning_level_rewards", Category.ACCOUNTS, Scope.WORLD, "Burning level rewards",
                "As on GMS v272: a Burning character gets the event's level rewards (resources/data/burning-level-rewards.tsv) the first time it reaches each level while burning, once per account. Off: no level rewards. Only matters for Burning characters.",
                false, false),
        TERA_BURNING("tera_burning", Category.ACCOUNTS, Scope.WORLD, "Tera Burning (Challenger World)",
                "As on GMS v272: a new Challenger World character can take Tera Burning (2 more levels per level up from 10 to 200, up to 3 characters per account, no burn used) from the character select Burning button or @burning tera. Only matters while Challenger World is on.",
                false, false),
        CHALLENGER_WORLD("challenger_world", Category.ACCOUNTS, Scope.WORLD, "Challenger World",
                "Makes this world a Challenger World (GMS v272 season 4), keeping the Heroic or Interactive rules of its type: at most 5 characters per account, an account that makes a character here can't make one in a Challenger World of the other type, no Legion, link skill transfer, Monster Collection, character slot or storage expansions, House Wedding Ticket. Characters earn Challenger points and coins from level and boss missions and climb the tiers (resources/data/challenger-missions.tsv, challenger-tiers.tsv). The season's dates are the event.challenger.* settings in server.properties. Off: a normal world.",
                false, false),
        CHALLENGER_LEAP_WORLD("challenger_leap_world", Category.ACCOUNTS, Scope.WORLD, "Challenger World Leap target",
                "The world a Challenger World character moves to in the season's World Leap (event.challenger.leapStart to leapEnd): a world of the same type that isn't a Challenger World. -1: no World Leap. Only matters while Challenger World is on.",
                -1, -1, 255, false),
        STORY_SKIP("story_skip", Category.QUESTS, Scope.WORLD, "Heroic: job story skip (level 30)",
                "Heroic worlds (Interactive worlds always have it): the SKIP / PLAY screen at the start of a class tutorial: SKIP takes the character to level 30 with its 2nd job and its job story quests done. Off: the screen isn't shown and the tutorial plays.",
                true, false),
        HOME_SHOPPING_TIME("home_shopping_time", Category.QUESTS, Scope.WORLD, "Home: shopping trip time (%)",
                "How long a caretaker's Home shopping trip takes, in percent of the official time (the 6-hour packs take 6 hours at 100, 36 minutes at 10, about 4 at 1). The caretaker's Shopping bonus comes off first; a shortened trip ends on the next whole minute. 0 = instant: the caretaker comes straight back with the furnishing. 100 = official.",
                100, 0, 100, false),
        HOME_EVENT_SHOP("home_event_shop", Category.QUESTS, Scope.WORLD, "Home: event houses in Miranda's Shop",
                "Not official: Miranda's Shop also sells the Halloween Manor, Two-Story Maplemas Cabin and Eastern-Style Home blueprints (and their expansions), building packs and furnishings for Home Coins, as the official servers gave them only in limited events (resources/data/home-event-shop.tsv). Off: official, the shop sells only its own items.",
                false, false),
        PLUS_GIFT_BOXES("plus_gift_boxes", Category.ACCOUNTS, Scope.WORLD, "Plus Gift Boxes",
                "Each account gets the eight Plus Gift Boxes once, the first time one of its characters reaches level 30, 50, 60, 80, 90, 110, 120 and 150 (characters already past a level get theirs on their next login). Contents in resources/item-box-rewards.tsv. Off: no new boxes are given; boxes already given still open.",
                true, false),
        CHARACTER_SLOTS("character_slots", Category.ACCOUNTS, Scope.WORLD, "Character slots per world",
                "0 = official: character select opens only the login's own character slots (" + MaxSlotsModule.START_CHARACTERS + " to start, one more per Character Slot Coupon). Any other number: every login has at least that many character slots in this world, up to " + ServerConstants.MAX_CHARACTERS + "; coupons still add to the login's own count. A login that already has more characters in the world sees them all. Challenger Worlds and Quanah keep their own character slot counts either way.",
                0, 0, ServerConstants.MAX_CHARACTERS, false),
        EXTRA_INVENTORY_SLOTS("extra_inventory_slots", Category.ACCOUNTS, Scope.WORLD, "Extra inventory slots",
                "0 = official: the Equip, Use, Set-up and Etc tabs start with " + Inventory.START_SLOTS + " slots each and grow with Cash Shop slot coupons. Any other number: each of those tabs opens at least " + Inventory.START_SLOTS + " plus this many slots (up to " + Inventory.MAX_SLOTS + ") when a character is made or logs in. Bigger tabs stay as they are, and slots are never taken away.",
                0, 0, Inventory.MAX_SLOTS - Inventory.START_SLOTS, false),
        EXTRA_STORAGE_SLOTS("extra_storage_slots", Category.ACCOUNTS, Scope.WORLD, "Extra storage slots",
                "0 = official: storage starts with " + GameConstants.DEFAULT_TRUNK_SIZE + " slots and grows as on the official servers. Any other number: each account's storage opens at least " + GameConstants.DEFAULT_TRUNK_SIZE + " plus this many slots (up to " + GameConstants.MAX_TRUNK_SIZE + ") when the account is made or one of its characters logs in. A bigger storage stays as it is, and slots are never taken away.",
                0, 0, GameConstants.MAX_TRUNK_SIZE - GameConstants.DEFAULT_TRUNK_SIZE, false),

        BEAUTY_ALBUM_COUPONS("beauty_album_coupons", Category.ACCOUNTS, Scope.WORLD, "Beauty Album grows with slot coupons",
                "As on the official servers: the Beauty Album's hair, face and skin rooms grow only with Beauty Salon slot coupons (Cash Shop and Maple Rewards), one slot per coupon, up to " + BeautyAlbum.MAX_SLOTS + " hair and face and " + BeautyAlbum.MAX_SKIN_SLOTS + " skin slots. On in the Heroic preset. Off: a full room grows by " + BeautyAlbum.EXTEND_STEP + " slots by itself and the coupons aren't needed. Slots already open stay open either way.",
                false, false),

        BOTS_JOIN_LFG("bots_join_lfg", Category.BOTS, Scope.WORLD, "Bots join looking-for-group posts",
                "A bot of the right level may join a player's @lfg post that still has room after a couple of minutes (one bot per party, never the last free slot) for a party quest it can help with, a boss or training. It follows the leader, fights next to them, only picks up its own loot and leaves after the run. Off: no bot joins a post; bots already in a party leave after their run.",
                true, false),

        ERDA_REQUEST_DAILY("erda_request_daily", Category.RESETS, Scope.WORLD, "Erda's Request every day",
                "Erda's Request (Lv. 260+ after the 6th job, 5,000 Sacred Power enemies) can be done by every character every day for 3 Sol Erda. Off: as on the official servers: once a week per login, shared by every world (Thursday reset), for 9 Sol Erda and 90 Sol Erda Fragments.",
                true, false),
        EPIC_DUNGEON_RUNS("epic_dungeon_runs", Category.RESETS, Scope.WORLD, "Epic Dungeon runs",
                "How often Epic Dungeons (High Mountain, Angler Company) can be run. Official: two clears a week per account, one dungeon per character (Thursday reset). Every character weekly: every character can clear each Epic Dungeon once a week. Unlimited: a dungeon can be run again as soon as the last clear reward is claimed, with the full clear reward every time.",
                EpicDungeonRuns.UNLIMITED, arrayOf(EpicDungeonRuns.OFFICIAL, EpicDungeonRuns.PER_CHARACTER,
                        EpicDungeonRuns.UNLIMITED),
                arrayOf("Official", "Every character weekly", "Unlimited"), false),
        MONSTER_PARK_UNLIMITED("monster_park_unlimited", Category.RESETS, Scope.WORLD, "Unlimited Monster Park",
                "Monster Park can be cleared any number of times a day, with no entry tickets; the first clear of the day still gives the bonus coins. Off: as on the official servers: 7 clears a day per character, 14 per world, the first 2 free and the rest a ticket each.",
                true, false),
        MONSTER_PARK_EXTREME_UNLIMITED("monster_park_extreme_unlimited", Category.RESETS, Scope.WORLD, "Unlimited Monster Park Extreme",
                "Monster Park Extreme can be cleared any number of times. Off: as on the official servers: one clear a week per character, two per world (Thursday reset).",
                true, false),
        ARCANE_WEEKLY_UNLIMITED("arcane_weekly_unlimited", Category.RESETS, Scope.WORLD, "Unlimited Arcane River weekly content",
                "Arcane River weekly content (Spirit Savior, Midnight Chaser, ...) and its instant clears can be done any number of times. Off: as on the official servers: 3 clears a week per character (Thursday reset). Only matters while Arcane River weekly minigames is on.",
                true, false),

        RESET_TIME_ZONE("reset_time_zone", Category.SERVER, Scope.SERVER, "Reset time zone",
                "Daily, weekly and monthly resets (dailies, Daily Gift, boss clears, weekly quests, guild weeks, Monster Park, Arcane River, ...) happen at midnight in this time zone, and the game's clock shows this zone's time, so the day players see turns with the resets. A new server starts on UTC (as GMS); a server that already existed keeps its zone, Pacific (Los Angeles) if it never saved one. Takes effect at the next server start. When it changes, no day is repeated: moving to a later midnight, the current day runs on until midnight in the new zone; moving to an earlier one, the next day starts at the restart.",
                Type.ZONE, ResetClock.DEFAULT_ZONE_ID, 0, 0,
                arrayOf("America/Los_Angeles", "America/Denver", "America/Phoenix", "America/Chicago",
                        "America/New_York", "America/Anchorage", "Pacific/Honolulu", "America/Sao_Paulo", "UTC",
                        "Europe/London", "Europe/Berlin", "Europe/Moscow", "Asia/Singapore", "Asia/Shanghai",
                        "Asia/Seoul", "Asia/Tokyo", "Australia/Sydney"),
                arrayOf("Pacific (Los Angeles)", "Mountain (Denver)", "Mountain, no daylight saving (Phoenix)",
                        "Central (Chicago)", "Eastern (New York)", "Alaska (Anchorage)", "Hawaii (Honolulu)",
                        "Brasilia (Sao Paulo)", "UTC (as GMS)", "UK (London)", "Central Europe (Berlin)",
                        "Moscow", "Singapore (as MapleSEA)", "China (Shanghai)", "Korea (Seoul, as KMS)",
                        "Japan (Tokyo)", "Australia East (Sydney)"), true),

        // Heroic factors stack with existing rates; they never replace the server's saved tuning.
        HEROIC_MESO_MULTIPLIER("heroic_meso_multiplier", Category.DROPS, Scope.WORLD, "Heroic monster mesos (x)",
                "Multiplies monster mesos on Heroic worlds on top of the server meso rate. 6 = GMS Heroic.",
                6, 1, Integer.MAX_VALUE, false),
        HEROIC_CRYSTAL_MULTIPLIER("heroic_crystal_multiplier", Category.DROPS, Scope.WORLD, "Heroic crystal value (x)",
                "Multiplies the Interactive crystal price, including custom price scaling, on Heroic worlds. 5 = GMS Heroic.",
                5, 1, Integer.MAX_VALUE, false),
        HEROIC_BOSS_MIN_DAMAGE("heroic_boss_min_damage", Category.DROPS, Scope.WORLD, "Heroic boss reward damage share (%)",
                "On Heroic worlds a fighter needs this share of the damage dealt to a boss to get its rewards and crystal. 5 = GMS Heroic, 0 = every fighter.",
                5, 0, 100, false),
        HEROIC_CUBE_SHOP("heroic_cube_shop", Category.POWER, Scope.WORLD, "Heroic cube shop",
                "The Heroic Cube Shop (@cubeshop, @menu > Shops) sells Potential cubes for mesos. Off: the shop is closed.",
                true, false),
        HEROIC_CUSTOM_CUBE_PRICES("heroic_custom_cube_prices", Category.POWER, Scope.WORLD, "Custom Heroic cube prices",
                "Uses this server's legacy cube prices and bulk discounts instead of the official Heroic catalog. Only matters while Heroic cube shop is on.",
                false, false),

        // drops and rates
        MOB_SPAWN_RATE("mob_spawn_rate", Category.DROPS, Scope.WORLD, "Mob spawn rate %",
                "Mobs a map holds, in % of the official count.",
                Math.round(GameConstants.MOB_SPAWN_RATE_MULTIPLIER * 100).toInt(), 25, 400, false),
        MOB_CAPACITY_MAX("mob_capacity_max", Category.DROPS, Scope.WORLD, "Max mobs per map",
                "Cap on mobs in one map with a single player, however big the map.",
                GameConstants.MAX_FIELD_MOB_CAPACITY, 10, 200, false),
        MOB_CAPACITY_MAX_BUSY("mob_capacity_max_busy", Category.DROPS, Scope.WORLD,
                "Max mobs with " + GameConstants.FIELD_MOB_CAPACITY_FULL_USERS + "+ players",
                "Cap a map grows to when " + GameConstants.FIELD_MOB_CAPACITY_FULL_USERS + " or more players are in it.",
                GameConstants.MAX_FIELD_MOB_CAPACITY_BUSY, 10, 300, false),
        MOB_SPAWN_SPACING("mob_spawn_spacing", Category.DROPS, Scope.WORLD, "Mob spawn spacing",
                "A spawn point waits while a monster is within " + GameConstants.MOB_CHECK_RECT.right
                        + " pixels of it. Off: monsters can stack on it until the map is full.",
                false, false),
        SPELL_TRACE_DROP_CHANCE("spell_trace_drop_chance", Category.DROPS, Scope.WORLD, "Spell Trace drop chance (%)",
                "How often monsters drop Spell Traces, in % of the drop tables (most monsters are at 0.5% before the drop rate). The Spell Trace rate sets how many drop.",
                100, 0, 1000, false),
        GENERIC_LEVEL_DROPS("generic_level_drops", Category.DROPS, Scope.WORLD, "Extra potions on every monster",
                "Every ordinary monster also rolls a level-banded set of potions and food (5% each) on top of its own drop table. Official monsters have no such extra drops. Off: only the monster's own table drops.",
                true, false),
        EQUIP_DROP_CHANCE("equip_drop_chance", Category.DROPS, Scope.WORLD, "Equipment drop chance (per 10,000)",
                "Ordinary monsters drop the armor and weapons of their level band (its level ±10, from resources/data/equip-drop-catalog.tsv), whatever the killer's level: this is the chance a kill drops one of them, out of 10,000, before the drop rate and drop-rate gear. GMS is about 119 (1.19%). Class-only or every class follows Equips for your class only. 0 = off: monsters drop only the equipment on their own drop table.",
                EquipCatalogDrops.DEFAULT_CHANCE, 0, GameConstants.MAX_DROP_CHANCE, false),
        HOME_FURNISHING_DROP_CHANCE("home_furnishing_drop_chance", Category.DROPS, Scope.WORLD, "Home boss furnishing drop chance (per 10,000)",
                "The chance, out of 10,000 and before the drop rate and drop-rate gear, that a boss clear drops its Home trophy furnishing (resources/data/home-boss-furnishings.tsv: Zakum's Hand Table, Lucid's Canopy Bed and the rest, on the difficulties GMS drops them). GMS publishes no rate and players find them rare, so 100 (1%) is a guess. 0 = off.",
                HomeFurnishingDrops.DEFAULT_CHANCE, 0, GameConstants.MAX_DROP_CHANCE, false),
        CHARM_EXP_MULTIPLIER("charm_exp_multiplier", Category.DROPS, Scope.WORLD, "Charm EXP from items (x)",
                "Charm EXP from equipping or using items and from titles is multiplied by this. 1 = official.",
                GameConstants.CHARM_EXP_MULTIPLIER, 1, 50, false),

        // power items
        SOL_ERDA_ENERGY_CHANCE("sol_erda_energy_chance", Category.POWER, Scope.WORLD, "Faint Sol Erda Energy chance (per 10,000)",
                "Chance a Lv. 260+ monster in Grandis drops Faint Sol Erda Energy for a 6th job killer, out of 10,000, before the drop rate and the Sol Erda rate. 0 = none.",
                HexaEffects.FAINT_ENERGY_DROP_CHANCE, 0, 10000, false),
        SOL_ERDA_FRAGMENT_CHANCE("sol_erda_fragment_chance", Category.POWER, Scope.WORLD, "Sol Erda Fragment chance (per 10,000)",
                "Chance a Lv. 260+ monster in Grandis drops a Sol Erda Fragment for a 6th job killer, out of 10,000, before the drop rate and the Sol Erda rate. 0 = none.",
                HexaEffects.FRAGMENT_DROP_CHANCE, 0, 10000, false),
        ARCANE_SYMBOL_CHANCE("arcane_symbol_chance", Category.POWER, Scope.WORLD, "Arcane Symbol drops (per 10,000)",
                "How often Arcane River monsters drop Arcane Symbols, out of 10,000 of this server's tables (about 10% a kill before the drop rate). Official is about 6. 100 = 1%. 0 = none.",
                6, 0, 100000, false),
        SACRED_SYMBOL_DROPS("sacred_symbol_drops", Category.POWER, Scope.WORLD, "Sacred Symbol drops (%)",
                "How often Grandis monsters drop Sacred Symbols, in % of this server's tables (about 10% a kill before the drop rate). Official is about 1. 0 = none.",
                1, 0, 1000, false),
        NODESTONE_DROPS("nodestone_drops", Category.POWER, Scope.WORLD, "Nodestone drops (%)",
                "How often monsters drop Nodestones, in % of this server's tables. Official is about 3. 0 = none.",
                3, 0, 1000, false),
        MEDAL_OF_HONOR_CHANCE("medal_of_honor_chance", Category.POWER, Scope.WORLD, "Medal of Honor chance (per 10,000)",
                "Chance a Lv. 30+ monster drops a Medal of Honor (Honor EXP for Inner Ability), out of 10,000, before the drop rate. Boss clears always drop a Boss Medal of Honor. 0 = none.",
                ItemConstants.MEDAL_OF_HONOR_DROP_CHANCE, 0, 10000, false),
        MOB_CUBE_FLAME_CHANCE("mob_cube_flame_chance", Category.POWER, Scope.WORLD, "Cubes and flames from monsters (per 10,000)",
                "Chance a monster of level 30 and up drops a cube (Mystical below 120, Hard to 199, Solid from 200), and separately one of level 60 and up a Rebirth Flame (Powerful below 160, Eternal from 160), out of 10,000, before the drop rate. 2 = 1 in 5,000 kills. 0 = none. Bosses drop the cubes on their own drop tables whatever this is set to.",
                CubeDrops.MOB_CHANCE, 0, 10000, false),
        HEROIC_MESO_FLAME("heroic_meso_flame", Category.POWER, Scope.WORLD, "Flame resets for mesos",
                "The flame window can reroll bonus stats for mesos, like on Heroic worlds. Off: flames only.",
                true, false),
        HEROIC_MESO_POTENTIAL_RESET("heroic_meso_potential_reset", Category.POWER, Scope.WORLD, "Potential resets for mesos",
                "The potential window can reroll potentials for mesos, like on Heroic worlds. Off: cubes only.",
                true, false),
        EXTRACT_SPELL_TRACES("extract_spell_traces", Category.POWER, Scope.WORLD, "Spell Traces from disassembling",
                "Disassembling equips gives Spell Traces on top of the Magic Powder.",
                true, false),

        // boss rewards
        BOSS_SOUL_CHANCE("boss_soul_chance", Category.BOSS_REWARDS, Scope.WORLD, "Souls from boss clears (%)",
                "Chance a boss clear drops one of that boss's souls. 0 = none.",
                SoulWeaponData.BOSS_SOUL_CHANCE / 100, 0, 100, false),
        FIELD_BOSS_SOUL_CHANCE("field_boss_soul_chance", Category.BOSS_REWARDS, Scope.WORLD, "Souls from field bosses (%)",
                "Same for field bosses like Rex or Pianus. 0 = none.",
                SoulWeaponData.AREA_BOSS_SOUL_CHANCE / 100, 0, 100, false),
        MAGNIFICENT_SOUL_CHANCE("magnificent_soul_chance", Category.BOSS_REWARDS, Scope.WORLD, "Magnificent souls (%)",
                "Share of dropped souls that are Magnificent.",
                SoulWeaponData.MAGNIFICENT_SOUL_PERCENT, 0, 100, false),
        SOUL_SHARD_DROPS("soul_shard_drops", Category.BOSS_REWARDS, Scope.WORLD, "Soul Shard drops (%)",
                "How often bosses drop Soul Shards, in % of this server's tables (30% a clear). Official is about 3 (1% a clear).",
                100, 0, 1000, false),
        CRA_RUNES("cra_runes", Category.BOSS_REWARDS, Scope.WORLD, "Chaos Root Abyss runes per clear",
                "How many of each Yggdrasil Rune the Chaos Root Abyss bosses drop.",
                4, 0, 100, false),
        PIECE_BOXES("piece_boxes", Category.BOSS_REWARDS, Scope.WORLD, "Piece boxes per clear",
                "How many \"Piece of\" boxes the Chaos Root Abyss bosses and Cygnus drop when they drop them. To turn them off, set Piece box chance to 0.",
                5, 1, 100, false),
        PIECE_BOX_CHANCE("piece_box_chance", Category.BOSS_REWARDS, Scope.WORLD, "Piece box chance (%)",
                "Chance those bosses drop their Piece boxes, before the drop rate. Official is 35. 0 = none.",
                100, 0, 100, false),
        GOLLUX_PENNIES("gollux_pennies", Category.BOSS_REWARDS, Scope.WORLD, "Gollux Pennies (%)",
                "How many Gollux Pennies the Gollux fight drops, in % of this server's tables (3x official). Official is 33.",
                100, 0, 1000, false),
        GOLLUX_COINS("gollux_coins", Category.BOSS_REWARDS, Scope.WORLD, "Gollux Coins (%)",
                "How many Gollux Coins Gollux drops, in % of this server's tables (5x official). Official is 20.",
                100, 0, 1000, false),
        BOSS_CORES_DROPLETS("boss_cores_droplets", Category.BOSS_REWARDS, Scope.WORLD, "Lotus cores and Lucid droplets (%)",
                "How many Extraordinary Energy Cores (Lotus) and Butterfly Droplet Stones (Lucid) drop, in % of this server's tables (2x official). Official is 50.",
                100, 0, 1000, false),
        ETERNAL_BOX_DROPS("eternal_box_drops", Category.BOSS_REWARDS, Scope.WORLD, "Eternal box drops (%)",
                "How often Eternal Armor Boxes drop, in % of this server's tables (10% on Chaos and Hard, 20% on Extreme). Official is 10.",
                100, 0, 1000, false),
        BOSS_EQUIP_BOOST("boss_equip_boost", Category.BOSS_REWARDS, Scope.WORLD, "Better boss equip odds (%)",
                "Boss equips get this much more likely to drop, and rare ones (under 10% or 20% with the drop rate) go up to 15% or 25%. 0 = official odds.",
                GameConstants.BOSS_EQUIP_DROP_BONUS_PERCENT, 0, 300, false),
        CRYSTAL_TOP_PRICE("crystal_top_price", Category.BOSS_REWARDS, Scope.WORLD, "Top boss crystal price (millions)",
                "0 = each crystal sells for its GMS price. Set a price in millions of mesos for the most valuable crystal and the others scale down from it (for high-cost servers).",
                0, 0, 99_999, false),
        BOSS_FIRST_CLEAR_ANNOUNCE("boss_first_clear_announce", Category.BOSS_REWARDS, Scope.WORLD, "First clear announcements",
                "The whole world sees it when someone clears a boss and difficulty for the first time.",
                GameConstants.BOSS_FIRST_CLEAR_ANNOUNCE, false),

        // loot and QoL
        NO_MAXED_SYMBOL_DROPS("no_maxed_symbol_drops", Category.LOOT, Scope.WORLD, "No drops of maxed symbols",
                "Monsters stop dropping an Arcane or Sacred Symbol for a player who already has it at max level.",
                GameConstants.NO_DROPS_FOR_MAXED_ARCANE_SYMBOLS, false),
        AUTO_MERGE_SYMBOLS("auto_merge_symbols", Category.LOOT, Scope.WORLD, "Symbols merge by themselves",
                "A new Arcane or Sacred Symbol goes straight into the one you wear and levels it up as far as your mesos allow.",
                GameConstants.AUTO_MERGE_SYMBOLS, false),
        SUMMARIZE_EQUIP_LOOT("summarize_equip_loot", Category.LOOT, Scope.WORLD, "One message for looted equips",
                "One line (\"3 Unique Equips, 5 Equips Obtained.\") instead of a message per equip picked up.",
                GameConstants.SUMMARIZE_EQUIP_LOOT, false),
        EXPIRY_WARNINGS("expiry_warnings", Category.LOOT, Scope.WORLD, "Expiring item warnings",
                "Players are told when an item is about to expire.",
                GameConstants.EXPIRY_WARNINGS, false),

        // classes and skills
        RESET_COOLDOWNS_AFTER_BOSS("reset_cooldowns_after_boss", Category.CLASSES, Scope.WORLD, "Cooldowns end after bosses",
                "Leaving a boss fight ends all skill cooldowns.",
                GameConstants.RESET_COOLDOWNS_AFTER_BOSS, false),
        JOB_PATH_REFUND_AP("job_path_refund_ap", Category.CLASSES, Scope.WORLD, "AP back on the first @job",
                "A beginner's first @job choice puts STR/DEX/INT/LUK back to 4 and returns the rest as AP.",
                GameConstants.JOB_PATH_REFUND_ABILITY_POINTS, false),

        // quests and story
        QUEST_READY_NOTICE("quest_ready_notice", Category.QUESTS, Scope.WORLD, "Quest ready notices",
                "Players are told when a quest is ready to turn in, and to whom.",
                GameConstants.QUEST_READY_NOTICE, false),

        // shops
        GOLDEN_LEAVES("golden_leaves", Category.SHOPS, Scope.WORLD, "Golden Maple Leaves",
                "Mesos past the limit below turn into Golden Maple Leaves (1 per billion), spent or traded back with @leaves. Off: mesos stop at the game's cap.",
                true, false),
        GOLDEN_LEAF_KEEP("golden_leaf_keep", Category.SHOPS, Scope.WORLD, "Mesos kept before Leaves (billions)",
                "Mesos up to this many billions stay mesos. Only matters while Golden Maple Leaves is on.",
                (GoldenLeafModule.KEEP_MESOS / 1_000_000_000L).toInt(), 1, 99, false),
        CASH_SHOP_PREFER_PREPAID("cash_shop_prefer_prepaid", Category.SHOPS, Scope.WORLD, "Cash Shop spends NX Prepaid first",
                "Cash Shop buys use NX Prepaid first, whichever NX type is picked.",
                GameConstants.CASH_SHOP_PREFER_PREPAID, false),

        // menu services
        ENHANCE_TRACE_MARKUP("enhance_trace_markup", Category.SERVICES, Scope.WORLD, "@enhance Spell Trace markup (%)",
                "Extra Spell Traces @enhance charges over scrolling by hand. Only matters while @enhance helper is on and Free @enhance is off.",
                GameConstants.AUTO_ENHANCE_TRACE_MARKUP_PERCENT, 0, 1000, false),
        ENHANCE_MESO_MARKUP("enhance_meso_markup", Category.SERVICES, Scope.WORLD, "@enhance meso markup (%)",
                "Extra mesos @enhance charges over doing it by hand. Only matters while @enhance helper is on and Free @enhance is off.",
                GameConstants.AUTO_ENHANCE_MESO_MARKUP_PERCENT, 0, 1000, false),
        OPTIMIZE_MESO_MARKUP("optimize_meso_markup", Category.SERVICES, Scope.WORLD, "@optimize meso markup (%)",
                "Extra mesos @optimize charges for Star Force, flames and cubes over doing it by hand. Only matters while @optimize helper is on.",
                GameConstants.OPTIMIZE_MESO_MARKUP_PERCENT, 0, 1000, false),
        OPTIMIZE_FEE("optimize_fee", Category.SERVICES, Scope.WORLD, "@optimize fee (% of mesos)",
                "What each @optimize run costs, in % of the mesos you carry. Only matters while @optimize helper is on.",
                GameConstants.OPTIMIZE_CONVENIENCE_FEE_PERCENT, 0, 100, false),
        TRANSMOG_FROM_STORAGE("transmog_from_storage", Category.SERVICES, Scope.WORLD, "Transmog from storage",
                "@transmog can copy looks from items in storage too.",
                GameConstants.TRANSMOG_FROM_STORAGE, false),

        // accounts and characters
        REBIRTH_MAX("rebirth_max", Category.ACCOUNTS, Scope.WORLD, "Rebirths per character",
                "How many times a character can be reborn. 0 = no limit. Only matters while Rebirth is on.",
                GameConstants.REBIRTH_MAX_COUNT, 0, 1000, false),
        REBIRTH_BONUS_AP("rebirth_bonus_ap", Category.ACCOUNTS, Scope.WORLD, "Bonus AP per rebirth",
                "Extra AP for each rebirth done, given at every rebirth (5 = 5, 10, 15, ...). Only matters while Rebirth is on.",
                GameConstants.REBIRTH_BONUS_AP, 0, 100, false),
        REBIRTH_RESET_STATS("rebirth_reset_stats", Category.ACCOUNTS, Scope.WORLD, "Rebirth resets stats",
                "A rebirth puts STR/DEX/INT/LUK, max HP/MP and AP back to a new character's. Off: stats are kept. Only matters while Rebirth is on.",
                GameConstants.REBIRTH_RESET_STATS, false),
        REBIRTH_PASSIVES_STACK("rebirth_passives_stack", Category.ACCOUNTS, Scope.WORLD, "Passives from earlier lives",
                "Passive skills of a reborn character's earlier classes keep counting. Takes effect at the next server start. Only matters for reborn characters (they keep their rebirths while Rebirth is off).",
                GameConstants.REBIRTH_PASSIVES_STACK, true),
        COMBAT_POWER_FROM_CLIENT("combat_power_from_client", Category.ACCOUNTS, Scope.WORLD,
                "Combat Power from the game",
                "A few seconds after a player enters a map, the server asks their game for the Combat Power its stat window shows, so the login screen and the info window others open show that same number. GMS asks only in boss maps. Off: they show the server's own estimate until the game is asked.",
                true, false),

        // events
        WINTER_COUNTDOWN("winter_countdown", Category.EVENTS, Scope.WORLD, "Winter Countdown",
                "The Winter Countdown event (Cassandra, Lv. 101+): a daily check-in for gifts, the Winter Pass for missed days and the Special Mission, between the dates below. Progress belongs to the account. Off: the event isn't listed and nothing in it can be used.",
                true, false),
        WINTER_START("winter_start", Category.EVENTS, Scope.WORLD, "Winter Countdown start (yyyyMMdd)",
                "The first day of Winter Countdown, in the server's time zone. The Special Mission runs from here until 5 days before the D-day. The game's window always shows 10/07/2026 in its picture. Only matters while Winter Countdown is on.",
                FeatureDates.WINTER_CLIENT_START, FeatureDates.FIRST, FeatureDates.LAST, false),
        WINTER_DDAY("winter_dday", Category.EVENTS, Scope.WORLD, "Winter Countdown D-day (yyyyMMdd)",
                "The first Winter Gift day: the countdown's last day is the day before, and Winter Gifts 1 to 14 are one a day from here. Must be at least 6 days after the start. Only matters while Winter Countdown is on.",
                FeatureDates.WINTER_CLIENT_DDAY, FeatureDates.FIRST, FeatureDates.LAST, false),
        WINTER_END("winter_end", Category.EVENTS, Scope.WORLD, "Winter Countdown end (yyyyMMdd)",
                "The last day of Winter Countdown. Must be at least 13 days after the D-day, so the 14 Winter Gift days fit. Only matters while Winter Countdown is on.",
                FeatureDates.WINTER_CLIENT_END, FeatureDates.FIRST, FeatureDates.LAST, false),
        WINTER_PASS_PRICE("winter_pass_price", Category.EVENTS, Scope.WORLD, "Winter Pass price (Maple Points)",
                "Maple Points one use of the Winter Pass costs: it completes one missed countdown day. Only matters while Winter Countdown is on.",
                WinterDefaults.PASS_PRICE, 0, 1_000_000, false),
        WINTER_KILLS_PER_FILL("winter_kills_per_fill", Category.EVENTS, Scope.WORLD, "Special Mission kills per fill",
                "Monsters near your level an account defeats for one Special Power fill. The game's window always reads \"2,000 enemies\". Only matters while Winter Countdown is on.",
                WinterDefaults.KILLS_PER_FILL, 1, 1_000_000, false),
        WINTER_FILLS_PER_WEEK("winter_fills_per_week", Category.EVENTS, Scope.WORLD, "Special Mission fills per week",
                "Special Power fills an account can make each week (from Thursday). The game's window stops offering Fill at 5. Only matters while Winter Countdown is on.",
                5, 1, 5, false),
        SUNNY_SUNDAY("sunny_sunday", Category.EVENTS, Scope.WORLD, "Sunny Sunday",
                "The Sunny Sunday perks and the Special Sunny Sunday window at every map entry (resources/data/sunny-sunday.tsv: runes every 10 minutes, a stronger rune EXP buff, Combo Kill orb, Monster Park clear and hunting Sol Erda bonuses). Sundays: on every Sunday in the server's time zone, as GMS. On / Off: always / never, whatever the day.",
                SunnySundayMode.SUNDAYS, arrayOf(SunnySundayMode.SUNDAYS, SunnySundayMode.ON, SunnySundayMode.OFF),
                arrayOf("Sundays", "On", "Off"), false),

        WORLD_LIST_POSITION("world_list_position", Category.SERVER, Scope.WORLD, "Place in the world list",
                "Where this world shows in world select. 0 = the usual place: Heroic worlds first, then Interactive, then Seasonal, each in the official order. 1 and up: worlds with a number come first, lowest number first, and each group's heading goes where its first numbered world is, so its other worlds follow under it. Worlds left on 0 come after the numbered ones of their group, in the usual order. Changes show at the next world select.",
                0, 0, WorldId.entries.size, false),

        // server
        AUTOSAVE_MINUTES("autosave_minutes", Category.SERVER, Scope.SERVER, "Autosave (minutes)",
                "How often everyone online is saved. 0 = only when the server stops. Takes effect at the next server start.",
                5, 0, 120, true),
        CONNECTION_IDLE_SECONDS("connection_idle_seconds", Category.SERVER, Scope.SERVER, "Idle connection limit (seconds)",
                "A connection that never sends anything for this long after it connects is closed. A connection that has sent at least one packet is left to the ping check, so a client waiting on the login or character select screen stays connected. 0 = never. Applies to connections made after the change.",
                GameConstants.CONNECTION_IDLE_SECONDS, 0, GameConstants.CONNECTION_IDLE_SECONDS_MAX, false),
        ATOMIC_CHAR_SAVE("atomic_char_save", Category.SERVER, Scope.SERVER, "One transaction per character save",
                "A character is saved on one database connection in one transaction: all of it is written or none of it, so an error half way leaves the last good save. Off: each part is written on its own.",
                false, false);

            private val choices: List<String> = if (choices == null) listOf() else choices.toList()

            private val choiceLabels: Map<String, String> = LinkedHashMap<String, String>().also { labels ->
                if (choices != null && choiceLabels != null) {
                    for (i in 0 until minOf(choices.size, choiceLabels.size)) {
                        labels[choices[i]] = choiceLabels[i]
                    }
                }
            }.let { Collections.unmodifiableMap(it) }

            /** An on/off switch. */
            constructor(
                key: String, category: Category, scope: Scope, label: String, description: String,
                defaultValue: Boolean, restartRequired: Boolean
            ) : this(
                key, category, scope, label, description, Type.BOOL, if (defaultValue) "1" else "0", 0, 1, null,
                null, restartRequired
            )

            /** A whole number between min and max. */
            constructor(
                key: String, category: Category, scope: Scope, label: String, description: String,
                defaultValue: Int, min: Int, max: Int, restartRequired: Boolean
            ) : this(
                key, category, scope, label, description, Type.INT, defaultValue.toString(), min, max, null, null,
                restartRequired
            )

            /** One of a fixed list of values. */
            constructor(
                key: String, category: Category, scope: Scope, label: String, description: String,
                defaultValue: String, choices: Array<String>, restartRequired: Boolean
            ) : this(
                key, category, scope, label, description, Type.CHOICE, defaultValue, 0, 0, choices, null,
                restartRequired
            )

            /** One of a fixed list of values, each with the name the page shows for it (choiceLabels[i] for choices[i]). */
            constructor(
                key: String, category: Category, scope: Scope, label: String, description: String,
                defaultValue: String, choices: Array<String>, choiceLabels: Array<String>, restartRequired: Boolean
            ) : this(
                key, category, scope, label, description, Type.CHOICE, defaultValue, 0, 0, choices, choiceLabels,
                restartRequired
            )

            constructor(
                key: String, category: Category, scope: Scope, label: String, description: String, type: Type,
                defaultText: String, min: Int, max: Int, choices: Array<String>?, restartRequired: Boolean
            ) : this(
                key, category, scope, label, description, type, defaultText, min, max, choices, null, restartRequired
            )

            fun getKey(): String = key

            fun getDefaultText(): String = defaultText

            fun getCategory(): Category = category

            fun getScope(): Scope = scope

            fun isApplicableTo(worldType: WorldType?): Boolean = when (this) {
                HEROIC_FAMILIAR_OFFICIAL_LIKE, HEROIC_ARTIFACT_STARTING_POINTS,
                HEROIC_MESO_MULTIPLIER, HEROIC_CRYSTAL_MULTIPLIER, HEROIC_BOSS_MIN_DAMAGE,
                HEROIC_CUSTOM_CUBE_PRICES, STORY_SKIP -> worldType == WorldType.Reboot

                else -> worldType != null
            }

            /** As [isApplicableTo] with a world type, also leaving out a setting another of the world's settings overrides. */
            fun isApplicableTo(worldType: WorldType?, values: FeatureValues): Boolean {
                if (this == FAMILIAR_SUMMON_GAUGE && HEROIC_FAMILIAR_OFFICIAL_LIKE.isApplicableTo(worldType) &&
                    values.on(HEROIC_FAMILIAR_OFFICIAL_LIKE)
                ) {
                    return false
                }
                return isApplicableTo(worldType)
            }

            fun getLabel(): String = label

            fun getDescription(): String = description

            fun getType(): Type = type

            fun getMin(): Int = min

            fun getMax(): Int = max

            fun getChoices(): List<String> = choices

            /** @return choice -> the name the page shows for it (empty when the choices are shown as they are) */
            fun getChoiceLabels(): Map<String, String> = choiceLabels

            fun isRestartRequired(): Boolean = restartRequired

            /**
             * @return the official servers' value in the same text form as the default, or null when there's no official
             * equivalent (our own features)
             */
            fun getVanillaText(): String? = when (this) {
                AUTO_LOOT, AUTO_LOOT_BOSS, ITEM_VAC, EQUIP_DROPS_FOR_KILLER_ONLY, NO_GENERIC_SCROLL_DROPS,
                NO_RECIPE_DROPS, BOSS_UI_IGNORE_QUESTS, SCROLLS_ALWAYS_SUCCEED, STAR_FORCE_ALWAYS_SUCCEEDS,
                ARCANE_SKIP, CUSTOM_EXP_CURVE, ERDA_REQUEST_DAILY, MONSTER_PARK_UNLIMITED,
                MONSTER_PARK_EXTREME_UNLIMITED,
                ARCANE_WEEKLY_UNLIMITED, HEROIC_MESO_FLAME, HEROIC_MESO_POTENTIAL_RESET,
                BOSS_FIRST_CLEAR_ANNOUNCE, NO_MAXED_SYMBOL_DROPS, AUTO_MERGE_SYMBOLS, SUMMARIZE_EQUIP_LOOT,
                RESET_COOLDOWNS_AFTER_BOSS, QUEST_READY_NOTICE, GOLDEN_LEAVES, CASH_SHOP_PREFER_PREPAID,
                GENERIC_LEVEL_DROPS, STAR_FORCE_BLUE_MAX_STARS -> "0"

                QUEST_DROPS_ONLY_WHILE_NEEDED, BOSS_COOLDOWNS, BURNING, BURNING_SKILLS, HYPER_BLINK,
                BURNING_LEVEL_REWARDS, TERA_BURNING, TOGGLE_SKILLS_KEPT -> "1"

                LUCK_BOOST, MOB_SPAWN_RATE -> "100"

                CHARM_EXP_MULTIPLIER, CRA_RUNES, PIECE_BOXES, SACRED_SYMBOL_DROPS -> "1"

                SOUL_SHARD_DROPS, NODESTONE_DROPS -> "3"

                ARCANE_SYMBOL_CHANCE -> "6"

                BOSS_CORES_DROPLETS -> "50"

                PIECE_BOX_CHANCE -> "35"

                GOLLUX_PENNIES -> "33"

                GOLLUX_COINS -> "20"

                ETERNAL_BOX_DROPS -> "10"

                BOSS_EQUIP_BOOST, CRYSTAL_TOP_PRICE, PRIME_LINE_CHANCE, HEROIC_ARTIFACT_STARTING_POINTS -> "0"

                RESET_TIME_ZONE -> "UTC"

                EPIC_DUNGEON_RUNS -> EpicDungeonRuns.OFFICIAL

                else -> null
            }

            /** @return the official servers' value as Boolean, Integer or String, or null (see [getVanillaText]) */
            fun getVanillaValue(): Any? {
                val t = getVanillaText()
                return if (t == null) null else parse(t)
            }

            /** @return the default as Boolean, Integer or String (by type) */
            fun getDefaultValue(): Any {
                val v = parse(defaultText)
                return v ?: fallback()
            }

            /** Only reached when an entry's own default is invalid (reported by [load]). */
            private fun fallback(): Any = when (type) {
                Type.BOOL -> false
                Type.INT -> min
                Type.CHOICE, Type.ZONE -> if (choices.isEmpty()) "" else choices[0]
            }

            /**
             * @return the text read from the table (or sent by the page) as Boolean, Integer or String, or null when it
             * isn't valid for this setting
             */
            fun parse(text: String?): Any? {
                if (text == null) {
                    return null
                }
                val t = text.trim()
                return when (type) {
                    Type.BOOL -> parseBool(t)
                    Type.INT -> parseInt(t)
                    Type.CHOICE -> parseChoice(t)
                    Type.ZONE -> parseZone(t)
                }
            }

            private fun parseInt(t: String): Int? {
                val v = t.toIntOrNull() ?: return null
                return if (v < min || v > max || isDate() && FeatureDates.date(v) == null) null else v
            }

            /** @return whether the whole number is a calendar date written yyyyMMdd */
            fun isDate(): Boolean = this == WINTER_START || this == WINTER_DDAY || this == WINTER_END

            private fun parseChoice(t: String): String? {
                for (c in choices) {
                    if (c.equals(t, ignoreCase = true)) {
                        return c
                    }
                }
                return null
            }

            /** @return the text a value is saved as */
            fun format(value: Any?): String {
                if (value is Boolean) {
                    return if (value) "1" else "0"
                }
                return value.toString()
            }

            companion object {
                @JvmStatic
                fun getByKey(key: String): Feature? {
                    for (f in entries) {
                        if (f.key.equals(key, ignoreCase = true)) {
                            return f
                        }
                    }
                    return null
                }

                private fun parseZone(t: String): String? {
                    val z: ZoneId = ResetClock.parseZone(t) ?: return null
                    return z.id
                }

                private fun parseBool(t: String): Boolean? = when (t.lowercase(Locale.ROOT)) {
                    "1", "true", "on", "yes" -> true
                    "0", "false", "off", "no" -> false
                    else -> null
                }
            }
        }

    /**
     * Sets of values the admin page and the desktop app can fill in (they only fill the form; nothing is saved until
     * someone saves). Each preset gives every setting a value: the ones it names, the rest their default. Exported in
     * definitions.json ("presets") and in GET /api/admin/features.
     */
    enum class Preset(private val presetName: String, private val description: String) {
        SWORDIE_PLUS("Swordie Plus", "Every setting at its default: how Swordie Plus normally plays."),
        GMS_LIKE(
            "GMS-like",
            "As close to the official servers as the settings go: no auto-loot, item vac or loot " +
                    "filters, real scroll and Star Force odds, boss cooldowns, official monster density, official EXP table, job quests only, no " +
                    "@job, no rebirths, no story or Arcane River skips, no services or helper commands from anywhere, no new player " +
                    "helpers, official drop " +
                    "chances and boss reward amounts where we know them. Burning stays on, as on the official servers."
        ),
        HEROIC(
            "Heroic", "GMS v271 Heroic rules with existing custom drops and saved choices preserved. " +
                    "Meso pets and auto-loot remain available until pet collection is verified."
        ),
        CASUAL(
            "Casual", "The conveniences without the automation: job paths with automatic job advancement, the " +
                    "gentler EXP curve, scrolls and Star Force that never fail, no boss cooldowns, every command, " +
                    "service and new player helper; but loot drops on the ground, no item vac or loot filters, the " +
                    "boss window needs its quests, and @enhance costs as usual."
        ),
        ;

        fun getName(): String = presetName

        fun getDescription(): String = description

        /** @return every setting's value in this preset (built on each call, so nothing runs while the class loads) */
        fun getValues(): Map<Feature, Any> {
            val m = EnumMap<Feature, Any>(Feature::class.java)
            for (f in Feature.entries) {
                m[f] = f.getDefaultValue()
            }
            when (this) {
                GMS_LIKE -> {
                    for (f in Feature.entries) {
                        val v = f.getVanillaValue()
                        if (v != null && f.getType() != Type.ZONE) {
                            m[f] = v
                        }
                    }
                    // every switch group off; boss cooldowns on (the official servers have them)
                    setAll(
                        m, false, Feature.AUTO_LOOT, Feature.AUTO_LOOT_BOSS, Feature.SILENT_LOOT, Feature.ITEM_VAC,
                        Feature.BOSS_UI_IGNORE_QUESTS, Feature.FREE_ENHANCE, Feature.SCROLLS_ALWAYS_SUCCEED,
                        Feature.STAR_FORCE_ALWAYS_SUCCEEDS, Feature.JOB_PATHS, Feature.CUSTOM_EXP_CURVE,
                        Feature.REBIRTH
                    )
                    setAll(m, false, *LOOT_FILTERS)
                    setAll(m, false, *NEW_PLAYER_HELPERS)
                    setAll(m, false, *SERVICE_SWITCHES)
                    setCategory(m, false, Category.COMMANDS)
                    m[Feature.QUEST_DROPS_ONLY_WHILE_NEEDED] = true
                    m[Feature.BOSS_COOLDOWNS] = true
                    setAll(
                        m, false, Feature.ARCANE_SKIP,
                        Feature.ARCANE_SKIP_SYMBOLS, Feature.ARCANE_WEEKLY_MINIGAMES
                    )
                    setAll(
                        m, false, Feature.ERDA_REQUEST_DAILY, Feature.MONSTER_PARK_UNLIMITED,
                        Feature.MONSTER_PARK_EXTREME_UNLIMITED, Feature.ARCANE_WEEKLY_UNLIMITED
                    )
                    m[Feature.EPIC_DUNGEON_RUNS] = EpicDungeonRuns.OFFICIAL
                    m[Feature.BURNING] = true // the official servers have Hyper Burning
                    m[Feature.PLUS_GIFT_BOXES] = false
                    m[Feature.HOME_SHOPPING_TIME] = 100 // official shopping trip hours
                    m[Feature.HOME_EVENT_SHOP] = false // the event houses were limited-time officially
                    m[Feature.LUCK_BOOST] = 100 // official odds
                    m[Feature.MOB_SPAWN_RATE] = 100 // official monster density
                }

                HEROIC -> {
                    m.putAll(GMS_LIKE.getValues())
                    // official map caps and spawn spacing, as the Heroic preset had before upstream's density settings
                    m[Feature.MOB_CAPACITY_MAX] = 40
                    m[Feature.MOB_CAPACITY_MAX_BUSY] = 80
                    m[Feature.MOB_SPAWN_SPACING] = true
                    m[Feature.PLUS_GIFT_BOXES] = Feature.PLUS_GIFT_BOXES.getDefaultValue()
                    m[Feature.STORY_SKIP] = false // Heroic worlds play the job story (upstream made it always on)
                    m[Feature.ARCANE_WEEKLY_MINIGAMES] = true
                    m[Feature.BEAUTY_ALBUM_COUPONS] = true // the official Beauty Album growth
                    for (f in preservedHeroicDropFeatures()) {
                        m[f] = f.getDefaultValue()
                    }
                    setAll(
                        m, true, Feature.HEROIC_MESO_FLAME, Feature.HEROIC_CUBE_SHOP,
                        Feature.REMOTE_PETS, Feature.AUTO_LOOT, Feature.AUTO_LOOT_BOSS
                    )
                    setAll(m, false, Feature.HEROIC_MESO_POTENTIAL_RESET, Feature.HEROIC_CUSTOM_CUBE_PRICES)
                    // Retain the existing fallback until real-client pet collection passes acceptance.
                    m[Feature.ITEM_VAC] = Feature.ITEM_VAC.getDefaultValue()
                }

                CASUAL -> {
                    setAll(
                        m, false, Feature.AUTO_LOOT, Feature.AUTO_LOOT_BOSS, Feature.SILENT_LOOT, Feature.ITEM_VAC,
                        Feature.BOSS_UI_IGNORE_QUESTS, Feature.FREE_ENHANCE, Feature.BOSS_COOLDOWNS
                    )
                    setAll(m, false, *LOOT_FILTERS)
                    setAll(
                        m, true, Feature.SCROLLS_ALWAYS_SUCCEED, Feature.STAR_FORCE_ALWAYS_SUCCEEDS,
                        Feature.JOB_PATHS, Feature.CUSTOM_EXP_CURVE
                    )
                    setAll(m, true, *NEW_PLAYER_HELPERS)
                    setAll(m, true, *SERVICE_SWITCHES)
                    setCategory(m, true, Category.COMMANDS)
                }

                else -> {
                }
            }
            return Collections.unmodifiableMap(m)
        }

        /** @return the preset as key -> the text a value is saved as ("1"/"0", a number or a choice) */
        fun getValueTexts(): Map<String, String> {
            val res = LinkedHashMap<String, String>()
            for ((feature, value) in getValues()) {
                if (feature.getType() == Type.ZONE) {
                    continue // a server's time zone isn't part of a preset
                }
                res[feature.getKey()] = feature.format(value)
            }
            return res
        }

        companion object {
            private val LOOT_FILTERS = arrayOf(
                Feature.EQUIP_DROPS_FOR_KILLER_ONLY,
                Feature.NO_GENERIC_SCROLL_DROPS, Feature.NO_RECIPE_DROPS, Feature.QUEST_DROPS_ONLY_WHILE_NEEDED
            )
            private val NEW_PLAYER_HELPERS = arrayOf(
                Feature.NEXT_HELPER,
                Feature.SPROUT_BONUS, Feature.RESTED_EXP, Feature.ONBOARDING_TIPS
            )
            private val SERVICE_SWITCHES = arrayOf(
                Feature.SWORDIE_COINS, Feature.REMOTE_SHOPS,
                Feature.REMOTE_SELL, Feature.REMOTE_ARI, Feature.REMOTE_PETS, Feature.REMOTE_STORAGE,
                Feature.REMOTE_ENHANCE, Feature.REMOTE_OPTIMIZE, Feature.REMOTE_VMATRIX, Feature.REMOTE_REBIRTH,
                Feature.REMOTE_BOSS_ENTRY
            )

            private fun setAll(m: MutableMap<Feature, Any>, on: Boolean, vararg features: Feature) {
                for (f in features) {
                    m[f] = on
                }
            }

            private fun setCategory(m: MutableMap<Feature, Any>, on: Boolean, category: Category) {
                for (f in Feature.entries) {
                    if (f.getCategory() == category && f.getType() == Type.BOOL) {
                        m[f] = on
                    }
                }
            }
        }
    }

    /** Drop tuning restored after inheriting non-drop progression from GMS-like. */
    @JvmStatic
    fun preservedHeroicDropFeatures(): Set<Feature> {
        val features = EnumSet.of(
            Feature.SPELL_TRACE_DROP_CHANCE,
            Feature.SOL_ERDA_ENERGY_CHANCE, Feature.SOL_ERDA_FRAGMENT_CHANCE,
            Feature.ARCANE_SYMBOL_CHANCE, Feature.SACRED_SYMBOL_DROPS, Feature.NODESTONE_DROPS,
            Feature.MEDAL_OF_HONOR_CHANCE, Feature.MOB_CUBE_FLAME_CHANCE,
            Feature.EQUIP_DROPS_FOR_KILLER_ONLY, Feature.NO_GENERIC_SCROLL_DROPS,
            Feature.NO_RECIPE_DROPS, Feature.QUEST_DROPS_ONLY_WHILE_NEEDED, Feature.NO_MAXED_SYMBOL_DROPS
        )
        for (feature in Feature.entries) {
            if (feature.getCategory() == Category.BOSS_REWARDS) {
                features.add(feature)
            }
        }
        return Collections.unmodifiableSet(features)
    }

    /** Called after a reload changed values in effect, with the settings that changed. */
    fun interface Listener {
        fun changed(changed: Set<Feature>)
    }

    /** Every default; building it can't throw (parse never does). */
    private val DEFAULTS: Map<Feature, Any> = defaults()

    /** server.properties key: a preset whose values replace the defaults for settings with no row in the table. */
    const val PRESET_PROPERTY = "features.preset"

    private fun presetKey(name: String?): String =
        if (name == null) "" else name.replace("[\\s_-]".toRegex(), "").lowercase(Locale.ROOT)

    /** @return the preset named by [PRESET_PROPERTY] ("gms_like", "GMS-like", "casual", ...), or null */
    @JvmStatic
    fun configuredPreset(): Preset? {
        val name = try {
            ServerSettings.getString(PRESET_PROPERTY, "")
        } catch (e: Exception) {
            return null
        }
        val n = presetKey(name)
        if (n.isEmpty()) {
            return null
        }
        for (p in Preset.entries) {
            if (presetKey(p.name).equals(n) || presetKey(p.getName()).equals(n)) {
                return p
            }
        }
        log.warn("[Features] Unknown $PRESET_PROPERTY \"$name\"; using the defaults.")
        return null
    }

    /** @return the values settings without a saved row have: the configured preset's, else the defaults */
    private fun base(): Map<Feature, Any> {
        val p = configuredPreset()
        return if (p == null) DEFAULTS else p.getValues()
    }

    /** The server-wide values in effect; null until the first load, which means [DEFAULTS]. */
    @Volatile
    private var active: Map<Feature, Any>? = null

    /** The server-wide values read when the server started; "needs restart" settings keep these. */
    @Volatile
    private var atBoot: Map<Feature, Any>? = null

    private val listeners = CopyOnWriteArrayList<Listener>()

    /** Each world's game settings; null until the server installs them. */
    @Volatile
    private var worldFeatures: WorldFeatureService? = null

    // ------------------------------------------------------------------------------------------------- reading

    private fun snapshot(): Map<Feature, Any> = active ?: DEFAULTS

    private fun value(f: Feature): Any {
        requireServerScope(f)
        return snapshot()[f] ?: f.getDefaultValue()
    }

    /**
     * A world setting has no value for the whole server: it is read from the world of whatever owns the read.
     *
     * @throws IllegalArgumentException the setting is a world setting
     */
    private fun requireServerScope(f: Feature) {
        require(f.getScope() == Scope.SERVER) {
            f.getKey() + " is a world setting: read it through the world of the " +
                    "account, character, map or world it is for (forAccount, forCharacter, forField, forWorld)"
        }
    }

    /**
     * @return whether a server-wide on/off setting is on now (false for a setting that isn't on/off)
     * @throws IllegalArgumentException a world setting (see [forCharacter] and the others)
     */
    @JvmStatic
    fun on(f: Feature): Boolean = value(f) == true

    /**
     * @return the number in effect for a server-wide number setting (0 for a setting that isn't a number)
     * @throws IllegalArgumentException a world setting
     */
    @JvmStatic
    fun getInt(f: Feature): Int = value(f) as? Int ?: 0

    /**
     * @return the choice in effect for a server-wide choice setting ("" for a setting that isn't a choice)
     * @throws IllegalArgumentException a world setting
     */
    @JvmStatic
    fun choice(f: Feature): String {
        val v = value(f)
        return if (f.getType() == Type.CHOICE && v is String) v else ""
    }

    /**
     * @return the value in effect of a server-wide setting as Boolean, Integer or String
     * @throws IllegalArgumentException a world setting
     */
    @JvmStatic
    fun get(f: Feature): Any = value(f)

    /**
     * Puts each world's game settings in effect, once, as the server starts. The admin API edits this same service.
     *
     * @param service loaded with every world's profile
     */
    @Synchronized
    @JvmStatic
    fun installWorldFeatures(service: WorldFeatureService?) {
        requireNotNull(service) { "No world settings to install" }
        check(worldFeatures == null) { "The world settings are already installed" }
        worldFeatures = service
        RunEntries.watchWinter(service) { Server.getInstance().getAllOnlineCharacters() }
        RewardDisplaySender.watchWinter(service) { Server.getInstance().getAllOnlineCharacters() }
    }

    /** @return the world settings the server installed */
    @JvmStatic
    fun getWorldFeatures(): WorldFeatureService {
        return worldFeatures ?: throw IllegalStateException("The world settings aren't installed yet")
    }

    /** @return the installed world settings, or null before the server installs them (the export of a build) */
    internal fun installedWorldFeatures(): WorldFeatureService? = worldFeatures

    /**
     * @return the game settings in effect in a world (one that isn't running keeps those it had at the start); the
     * server's own settings for a world that has none
     */
    @JvmStatic
    fun forWorld(worldId: Int): FeatureValues = worldValues(worldId)

    /** @return the game settings of the account's world, also for an account that isn't logged in */
    @JvmStatic
    fun forAccount(account: Account?): FeatureValues {
        if (account == null) {
            return serverScope(NoWorld.NO_ACCOUNT)
        }
        return worldValues(account.getWorldId())
    }

    /**
     * @return the game settings of the character's account's world, so it works before the character has a client or
     * a map; the server's own settings for a character without an account
     */
    @JvmStatic
    fun forCharacter(chr: Char?): FeatureValues {
        if (chr == null) {
            return serverScope(NoWorld.NO_CHARACTER)
        }
        val account = chr.getAccount() ?: return serverScope(NoWorld.CHARACTER_WITHOUT_ACCOUNT)
        val worldId = account.getWorldId()
        val client = chr.getClient()
        if (client != null && client.getWorldId().toInt() != worldId) {
            warnOnce(NoWorld.CLIENT_IN_OTHER_WORLD)
        }
        return worldValues(worldId)
    }

    /**
     * The world a character is in: its account's, so it is known before the character has a client; a client it has
     * must be in the same world.
     *
     * @throws IllegalArgumentException no character, or a character without an account
     * @throws IllegalStateException    the character's client is in another world
     */
    @JvmStatic
    fun worldIdOf(chr: Char?): Int {
        requireNotNull(chr) { "No character to find the world of" }
        val account = chr.getAccount()
            ?: throw IllegalArgumentException("Character " + chr.getId() + " has no account, so it is in no world")
        val worldId = account.getWorldId()
        val client = chr.getClient()
        if (client != null && client.getWorldId().toInt() != worldId) {
            throw IllegalStateException(
                String.format(
                    "Character %d's account is in world %d but its client is in " +
                            "world %d", chr.getId(), worldId, client.getWorldId().toInt()
                )
            )
        }
        return worldId
    }

    /**
     * @return the game settings of the map's world, whoever is on it: the world of its channel, or of the instance it
     * was copied for; the server's own settings for a map in neither
     */
    @JvmStatic
    fun forField(field: Field?): FeatureValues {
        if (field == null) {
            return serverScope(NoWorld.NO_MAP)
        }
        val channel = field.getChannelInstance()
        val instance = field.getInstance()
        if (channel == null && instance == null) {
            return serverScope(NoWorld.MAP_WITHOUT_WORLD)
        }
        if (channel == null) {
            return worldValues(instance!!.getWorldId())
        }
        val worldId = channel.getWorldId().getVal()
        if (instance != null && instance.getWorldId() != worldId) {
            warnOnce(NoWorld.INSTANCE_IN_OTHER_WORLD)
        }
        return worldValues(worldId)
    }

    /** Reads of world settings that have no world (or two), each logged once */
    private enum class NoWorld(private val text: String) {
        NO_ACCOUNT("a read for no account"),
        NO_CHARACTER("a read for no character"),
        CHARACTER_WITHOUT_ACCOUNT("a character without an account"),
        CLIENT_IN_OTHER_WORLD("a character whose client is in another world than its account (the account's is used)"),
        NO_MAP("a read for no map"),
        MAP_WITHOUT_WORLD("a map in no channel or instance"),
        INSTANCE_IN_OTHER_WORLD("a map whose instance is in another world than its channel (the channel's is used)"),
        NOT_INSTALLED("a read before the world settings are installed"),
        UNKNOWN_WORLD("a world without game settings");

        fun text(): String = text
    }

    private val warned: MutableSet<NoWorld> = EnumSet.noneOf(NoWorld::class.java)

    @Volatile
    private var serverScopeValues: FeatureValues? = null

    private fun warnOnce(kind: NoWorld) {
        synchronized(warned) {
            if (!warned.add(kind)) {
                return
            }
        }
        log.warn(
            "[World settings] " + kind.text() + ": using the server's own settings where no world has them." +
                    " Logged once."
        )
    }

    private fun serverScope(kind: NoWorld): FeatureValues {
        warnOnce(kind)
        return forServer()
    }

    /** @return the world settings a read with no world gets: the configured preset's, else the defaults */
    @JvmStatic
    fun forServer(): FeatureValues {
        serverScopeValues?.let { return it }
        val world = EnumMap<Feature, Any>(Feature::class.java)
        val base = base()
        for (f in Feature.entries) {
            if (f.getScope() == Scope.WORLD) {
                world[f] = base[f] ?: f.getDefaultValue()
            }
        }
        val values = FeatureValues(world)
        serverScopeValues = values
        return values
    }

    /**
     * @return the settings of the character's account's world as that world has them, or null when they can't be read
     * (no account, no installed settings, a world without a state): never the server-wide stand-in
     */
    @JvmStatic
    fun ownWorldValues(chr: Char?): FeatureValues? {
        val installed = worldFeatures
        if (chr == null || chr.getAccount() == null || installed == null) {
            return null
        }
        return try {
            installed.state(chr.getAccount().getWorldId()).runtime()
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: IllegalStateException) {
            null
        }
    }

    private fun worldValues(worldId: Int): FeatureValues {
        val installed = worldFeatures ?: return serverScope(NoWorld.NOT_INSTALLED)
        return try {
            installed.state(worldId).runtime()
        } catch (e: IllegalArgumentException) {
            serverScope(NoWorld.UNKNOWN_WORLD)
        } catch (e: IllegalStateException) {
            serverScope(NoWorld.UNKNOWN_WORLD)
        }
    }

    @JvmStatic
    fun defaults(): Map<Feature, Any> {
        val m = EnumMap<Feature, Any>(Feature::class.java)
        for (f in Feature.entries) {
            m[f] = f.getDefaultValue()
        }
        return Collections.unmodifiableMap(m)
    }

    // ------------------------------------------------------------------------------------------------- loading

    /**
     * The outcome of a reload: ok is false when the table couldn't be read (the values in effect were kept).
     */
    class ReloadResult(private val ok: Boolean, private val changed: Set<Feature>) {
        fun ok(): Boolean = ok

        fun changed(): Set<Feature> = changed

        override fun equals(other: Any?): Boolean =
            other is ReloadResult && ok == other.ok && changed == other.changed

        override fun hashCode(): Int = 31 * ok.hashCode() + changed.hashCode()

        override fun toString(): String = "ReloadResult[ok=$ok, changed=$changed]"
    }

    /**
     * Reads the server-wide settings once while the server starts (after the migrations ran). Never throws.
     *
     * @return whether the table could be read (if not, the defaults are in effect)
     */
    @Synchronized
    @JvmStatic
    fun load(): Boolean {
        val problems = ArrayList<String>()
        for (f in Feature.entries) {
            if (f.parse(f.getDefaultText()) == null) {
                problems.add(f.getKey() + " has an invalid default (" + f.getDefaultText() + ")")
            }
        }
        val read = readOrNull(problems)
        val res = read ?: serverScope(base())
        val preset = configuredPreset()
        if (preset != null) {
            log.info(
                "[Features] Preset " + preset.getName() + " (" + PRESET_PROPERTY + ") for the settings not saved " +
                        "in " + TABLE + "."
            )
        }
        atBoot = res
        active = res
        warn(problems, read == null)
        return read != null
    }

    /**
     * Reads the server-wide settings again and puts the new values in effect (settings that need a restart keep their
     * start values). Never throws: if the table can't be read the values in effect are kept and one warning is logged.
     *
     * @return whether the table was read, and the settings whose value in effect changed
     */
    @JvmStatic
    fun reload(): ReloadResult {
        val changed = EnumSet.noneOf(Feature::class.java)
        synchronized(ServerFeatures::class.java) {
            val boot = atBoot
            if (boot == null) {
                // not loaded at boot yet: this first read is the boot read, so there's nothing to compare against
                return ReloadResult(load(), Collections.emptySet())
            }
            val problems = ArrayList<String>()
            val read = readOrNull(problems) ?: run {
                warn(problems, false)
                log.warn("[Features] Kept the settings in effect.")
                return ReloadResult(false, Collections.emptySet())
            }
            val old = snapshot()
            val next = EnumMap<Feature, Any>(Feature::class.java)
            for (f in read.keys) {
                var v: Any? = if (f.isRestartRequired()) boot[f] else read[f]
                if (v == null) {
                    v = f.getDefaultValue()
                }
                next[f] = v
                if (v != old[f]) {
                    changed.add(f)
                }
            }
            active = Collections.unmodifiableMap(next)
            warn(problems, false)
        }
        val result: Set<Feature> = Collections.unmodifiableSet(changed)
        if (changed.isNotEmpty()) {
            log.info("[Features] Reloaded, changed: $changed")
            for (l in listeners) {
                try {
                    l.changed(result)
                } catch (e: Exception) {
                    log.warn("[Features] A listener failed: $e")
                }
            }
        }
        return ReloadResult(true, result)
    }

    /**
     * @return every server-wide setting's saved value (defaults for missing or invalid rows), or null if the table
     * can't be read
     */
    private fun readOrNull(problems: MutableList<String>): Map<Feature, Any>? {
        val raw: Map<String, String> = try {
            HikariCPDataSource.getConnection().use { con ->
                val r = readRaw(con)
                con.rollback()
                r
            }
        } catch (e: Exception) {
            problems.add("could not read the " + TABLE + " table (" + e.message + ")")
            return null
        }
        val serverRows = LinkedHashMap<String, String>()
        for (f in Feature.entries) {
            if (f.getScope() == Scope.SERVER && raw.containsKey(f.getKey())) {
                serverRows[f.getKey()] = raw.getValue(f.getKey())
            }
        }
        return serverScope(resolve(configuredPreset(), serverRows, problems))
    }

    private fun serverScope(all: Map<Feature, Any>): Map<Feature, Any> {
        val server = EnumMap<Feature, Any>(Feature::class.java)
        all.forEach { (feature, value) ->
            if (feature.getScope() == Scope.SERVER) {
                server[feature] = value
            }
        }
        return Collections.unmodifiableMap(server)
    }

    /** Resolve saved overrides without database access; shared by startup and reload. */
    @JvmStatic
    fun resolve(preset: Preset?, raw: Map<String, String>, problems: MutableList<String>): Map<Feature, Any> {
        val base = if (preset == null) DEFAULTS else preset.getValues()
        val res = EnumMap<Feature, Any>(Feature::class.java)
        for (f in Feature.entries) {
            val text = raw[f.getKey()]
            val v = if (text == null) null else f.parse(text)
            if (text != null && v == null) {
                problems.add(f.getKey() + " has an invalid value (" + text + ")")
            }
            val b = base[f]
            res[f] = v ?: b ?: f.getDefaultValue()
        }
        return Collections.unmodifiableMap(res)
    }

    private fun warn(problems: List<String>, usingDefaults: Boolean) {
        if (problems.isNotEmpty()) {
            log.warn(
                "[Features] " + problems.joinToString("; ") +
                        if (usingDefaults) ". Using the defaults." else ". Those use their defaults."
            )
        }
    }

    /**
     * @return every row of the table as key -> saved text, unknown keys included (lower-cased keys, in table order)
     */
    @JvmStatic
    @Throws(SQLException::class)
    fun readRaw(con: Connection): Map<String, String> {
        val res = LinkedHashMap<String, String>()
        con.prepareStatement("SELECT name, value FROM $TABLE ORDER BY name").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    val name = rs.getString(1)
                    if (name != null) {
                        res[name.lowercase(Locale.ROOT)] = rs.getString(2)
                    }
                }
            }
        }
        return res
    }

    /**
     * @return the value a server-wide setting had when the server started (its default before the first load)
     * @throws IllegalArgumentException a world setting: its start values are its world's ([WorldFeatureService])
     */
    @JvmStatic
    fun getAtBoot(f: Feature): Any {
        requireServerScope(f)
        return atBoot?.get(f) ?: f.getDefaultValue()
    }

    // ----------------------------------------------------------------------------------------------- listeners

    /**
     * Runs after a reload changed values, on the thread that reloaded (the web API or AutoControl): keep it short and
     * hand anything heavy to the game's scheduler.
     */
    @JvmStatic
    fun addListener(l: Listener?) {
        if (l != null) {
            listeners.add(l)
        }
    }

    @JvmStatic
    fun removeListener(l: Listener?) {
        listeners.remove(l)
    }
}
