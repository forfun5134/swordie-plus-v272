package net.swordie.ms.constants

import net.swordie.ms.client.jobs.common.HexaSkillHandler
import net.swordie.ms.client.jobs.common.ItemSkillHandler
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.runestones.RuneStone
import net.swordie.ms.client.character.skills.Option
import net.swordie.ms.client.character.skills.SkillStat
import net.swordie.ms.client.character.skills.info.SecondAtomInfo
import net.swordie.ms.client.character.skills.info.SkillInfo
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat
import net.swordie.ms.client.jobs.Job
import net.swordie.ms.client.jobs.Zero
import net.swordie.ms.client.jobs.adventurer.BeastTamer
import net.swordie.ms.client.jobs.adventurer.Kinesis
import net.swordie.ms.client.jobs.adventurer.archer.Archer
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster
import net.swordie.ms.client.jobs.adventurer.archer.Marksman
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder
import net.swordie.ms.client.jobs.adventurer.magician.Bishop
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning
import net.swordie.ms.client.jobs.adventurer.magician.Magician
import net.swordie.ms.client.jobs.adventurer.pirate.Buccaneer
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer
import net.swordie.ms.client.jobs.adventurer.pirate.Corsair
import net.swordie.ms.client.jobs.adventurer.pirate.Jett
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate
import net.swordie.ms.client.jobs.adventurer.thief.BladeMaster
import net.swordie.ms.client.jobs.adventurer.thief.NightLord
import net.swordie.ms.client.jobs.adventurer.thief.Shadower
import net.swordie.ms.client.jobs.adventurer.thief.Thief
import net.swordie.ms.client.jobs.adventurer.warrior.DarkKnight
import net.swordie.ms.client.jobs.adventurer.warrior.Hero
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin
import net.swordie.ms.client.jobs.adventurer.warrior.Warrior
import net.swordie.ms.client.jobs.anima.HoYoung
import net.swordie.ms.client.jobs.anima.Lara
import net.swordie.ms.client.jobs.anima.Ren
import net.swordie.ms.client.jobs.common.OzSkillHandler
import net.swordie.ms.client.jobs.common.SoulSkillHandler
import net.swordie.ms.client.jobs.cygnus.BlazeWizard
import net.swordie.ms.client.jobs.cygnus.DawnWarrior
import net.swordie.ms.client.jobs.cygnus.Mihile
import net.swordie.ms.client.jobs.cygnus.NightWalker
import net.swordie.ms.client.jobs.cygnus.Noblesse
import net.swordie.ms.client.jobs.cygnus.ThunderBreaker
import net.swordie.ms.client.jobs.cygnus.WindArcher
import net.swordie.ms.client.jobs.flora.Adele
import net.swordie.ms.client.jobs.flora.Ark
import net.swordie.ms.client.jobs.flora.Illium
import net.swordie.ms.client.jobs.jianghu.MoXuan
import net.swordie.ms.client.jobs.legend.Aran
import net.swordie.ms.client.jobs.legend.Evan
import net.swordie.ms.client.jobs.legend.Legend
import net.swordie.ms.client.jobs.legend.Luminous
import net.swordie.ms.client.jobs.legend.Mercedes
import net.swordie.ms.client.jobs.legend.Phantom
import net.swordie.ms.client.jobs.legend.Shade
import net.swordie.ms.client.jobs.legend.SkillStealManager
import net.swordie.ms.client.jobs.nova.AngelicBuster
import net.swordie.ms.client.jobs.nova.Cadena
import net.swordie.ms.client.jobs.nova.Kain
import net.swordie.ms.client.jobs.nova.Kaiser
import net.swordie.ms.client.jobs.resistance.BattleMage
import net.swordie.ms.client.jobs.resistance.Blaster
import net.swordie.ms.client.jobs.resistance.Citizen
import net.swordie.ms.client.jobs.resistance.JaguarFlag
import net.swordie.ms.client.jobs.resistance.Mechanic
import net.swordie.ms.client.jobs.resistance.WildHunter
import net.swordie.ms.client.jobs.resistance.WildHunterInfo
import net.swordie.ms.client.jobs.resistance.Xenon
import net.swordie.ms.client.jobs.resistance.demon.Demon
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer
import net.swordie.ms.client.jobs.resistance.demon.Lethe
import net.swordie.ms.client.jobs.sengoku.Hayato
import net.swordie.ms.client.jobs.sengoku.Kanna
import net.swordie.ms.client.jobs.shine.SiaAstelle
import net.swordie.ms.client.jobs.shine.ErelLight
import net.swordie.ms.enums.BaseStat
import net.swordie.ms.enums.Stat
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.life.Summon
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.SkillData
import net.swordie.ms.util.Util
import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.util.function.IntPredicate
import java.util.function.Supplier
import java.util.concurrent.ConcurrentHashMap

object SkillConstants {
    const val PASSIVE_HYPER_MIN_LEVEL: Short = 140
    const val ACTIVE_HYPER_SKILL_1: Short = 140
    const val ACTIVE_HYPER_SKILL_2: Short = 160
    const val ACTIVE_HYPER_SKILL_3: Short = 190
    @JvmField
    val ACTIVE_HYPER_LEVELS: List<Short> = listOf(
        ACTIVE_HYPER_SKILL_1, // Lv140
        ACTIVE_HYPER_SKILL_2, // Lv170
        ACTIVE_HYPER_SKILL_3  // Lv190
    )
    const val HYPER_STAT_STR: Int = 80000400
    const val HYPER_STAT_DEX: Int = 80000401
    const val HYPER_STAT_INT: Int = 80000402
    const val HYPER_STAT_LUK: Int = 80000403
    const val HYPER_STAT_DF: Int = 80000406
    val HYPER_STAT_SKILLS: MutableSet<Int> = mutableSetOf(
        80000400,
        80000401,
        80000402,
        80000403,
        80000404,
        80000405,
        80000406,
        80000407,
        80000408,
        80000409,
        80000410,
        80000411,
        80000412,
        80000413,
        80000414,
        80000415,
        80000416,
        80000417,
        80000419,
        80000420,
        80000421,
        80000422,
    )
    val NO_RATE_HYPER_STAT_SKILLS: MutableSet<Int> = mutableSetOf(
        80000400,
        80000401,
        80000402,
        80000403,
    )
    val INVISIBLE_SKILLS_NOT_IN_WZ: MutableSet<Int> = mutableSetOf(
        // HoYoung
        164111005, // Stone Tremor (Clone/True)
        // Kain
        63120140, // [Possess/Execute]
        63121140,
        63121141, // ~
        63001100, // [Possess] Strike Arrow
        63101100, // [Possess] Strike Arrow
        63101104, // [Possess] Scattering Shot
        // Hayato
        41120013, // Akatsuki Trace
        // Kinesis
        142120002, // Ultimate - Psychic Shot
    )
    private val log: Logger = LogManager.getLogger()
    const val LEVEL_UP_DAMAGE_SKILL_ID: Int = 80001770
    // shared skills whose attack packets carry extra fields
    const val SOUL_SHEAR: Int = 80001835
    const val BOMB_PUNCH: Int = 80001913
    const val SPIKES_ROYALE: Int = 80001914
    const val BOMB_PUNCH_2: Int = 80001915
    const val SMASH_SWING: Int = 80001925
    const val BOMB_PUNCH_3: Int = 80001926
    const val BOMB_PUNCH_4: Int = 80001927
    const val SMASH_SWING_2: Int = 80001936
    const val SMASH_SWING_3: Int = 80001937
    const val SMASH_SWING_4: Int = 80001938
    const val AURORA_DOLPHIN_MOUNT: Int = 80002448
    @JvmField
    val ERDA_EXPLOSION: Int = 80002682; // Erda Spectrum
    const val NEROTAS_POWER_PROTECTION: Int = 80002819
    @JvmField
    val SURGING_BLADE: Int = 80011045; // named in older data
    @JvmField
    val ETHER_PULSE: Int = 80011046; // named in older data
    const val LINK_SKILL_1_LEVEL: Short = 70
    const val LINK_SKILL_2_LEVEL: Short = 120
    const val LINK_SKILL_3_LEVEL: Short = 210
    const val ZERO_LINK_SKILL_1_LEVEL: Short = 115
    const val ZERO_LINK_SKILL_2_LEVEL: Short = 140
    const val ZERO_LINK_SKILL_3_LEVEL: Short = 165
    const val ZERO_LINK_SKILL_4_LEVEL: Short = 190
    const val ZERO_LINK_SKILL_5_LEVEL: Short = 215
    const val HERBALISM_SKILL: Int = 92000000
    const val MINING_SKILL: Int = 92010000
    const val SMITHING_CRAFT_SKILL: Int = 92020000
    const val ACCESSORY_CRAFT_SKILL: Int = 92030000
    const val ALCHEMY_CRAFT_SKILL: Int = 92040000
    const val MAKING_SKILL_EXPERT_LEVEL: Int = 10
    const val MAKING_SKILL_MASTER_LEVEL: Int = 11
    const val MAKING_SKILL_MEISTER_LEVEL: Int = 12
    // 272 0x140d92740: the craft window refuses at 500 fatigue a day, 600 on Heroic worlds
    const val MAKING_FATIGUE_DAILY_CAP: Int = 500
    const val MAKING_FATIGUE_DAILY_CAP_HEROIC: Int = 600

    // used for char specific Xenon pod cooldown.
    const val XENON_POD_FOR_COOLDOWN: Int = 899999999
    const val VAMPIRIC_TOUCH_COOLDOWN: Int = 899999998
    const val TIME_LEAP_COOLDOWN: Int = 899999997
    @JvmField
    val CARDINAL_TORRENT_COOLDOWN: Int = Pathfinder.CARDINAL_TORRENT + 200
    const val GUILD_SKILL_BASE: Int = 91000000
    @JvmField
    val GUILD_SKILL_END: Int = 91000044; // includes the Reboot tree's 91000041-44
    const val GUILD_NOBLESSE_BASE: Int = 91001022
    const val GUILD_NOBLESSE_END: Int = 91001025
    const val GUILD_SKILL_BASE_2: Int = 91001016
    const val GUILD_SKILL_END_2: Int = 91001021
    const val STARLIGHT_EXPLOSION: Int = 80000257
    const val PETITE_AVATAR: Int = 80000260
    const val HYPER_STAT_HP: Int = 80000404
    const val HYPER_STAT_CRITICAL_RATE: Int = 80000409
    const val LIBERATE_THE_RUNE_OF_THUNDER: Int = 80001756
    const val LIBERATE_THE_RUNE_OF_THUNDER_2: Int = 80001762
    const val SHIKIGAMI_HAUNTING_3RD_HIT: Int = 80001850
    const val M_FORCE_GO: Int = 80002206
    const val SILVER_CREST: Int = 80002325
    const val GOLD_CREST: Int = 80002326
    const val PLATINUM_CREST: Int = 80002327
    const val DIAMOND_CREST: Int = 80002328
    const val MASTER_CREST: Int = 80002329
    const val MOONLIGHT_SPATIAL_TRANSFER: Int = 80002393
    const val MOONLIGHT_HP_RECOVERY: Int = 80002394
    const val MOONLIGHT_WEB_SWEEP: Int = 80002395
    const val MOONLIGHT_INVINCIBILITY: Int = 80002421
    const val FRUITFUL_BOUNTY: Int = 80002452
    const val REMEMBERING_THE_JOURNEY: Int = 80002599
    const val ALLIED_ENCOURAGEMENT: Int = 80002601
    const val PIXEL_WARRIORS: Int = 80002725
    const val MONSTER_BUSTERS: Int = 80002734
    const val SUMMON_SILVERBRISTLE: Int = 80002747
    const val PAPYRUS_OF_LUCK: Int = 80002753
    const val RIFTBRINGER: Int = 80002779
    const val NEROTA_RELIC_HUNT: Int = 80002801
    const val EXPLODING_ROBOT_KABOOM_BOMBER: Int = 80002813
    const val GLORY_GUARD_MEDAL: Int = 80002838
    const val REWIRE: Int = 80003669
    const val ANGLER_PROTO_SUIT: Int = 80003686
    const val PROTO_SUIT_CANNON: Int = 80003689
    const val MATTER_ANTIMATTER_SHIELD: Int = 80003757
    const val BIFROST: Int = 80003850
    const val ENDURING_WILL: Int = 80003894
    const val CHAOS_CANNON_OF_MASS_DESTRUCTION: Int = 80004307
    const val INSPECTORS_CANNON_OF_MASS_DESTRUCTION: Int = 80012979
    const val NATURES_ROAR: Int = 80011787
    const val VESTIGE_OF_DIVINITY: Int = 400001098
    const val HEXA_SHADOW_WALKER: Int = 500001031
    const val HEXA_SHADOW_WALKER_2: Int = 500001033
    const val HEXA_SHADOW_WALKER_3: Int = 500001035
    @JvmStatic
    fun getPrefix(skillID: Int): Int {
        var prefix = skillID / 10000
        if (prefix == 8000) {
            prefix = skillID / 100
        }
        return prefix
    }
    @JvmStatic
    fun isSkillNeedMasterLevel(skillId: Int): Boolean {
        if (isIgnoreMasterLevel(skillId)
                || (skillId / 1000000 == 92 && (skillId % 10000 == 0))
                || isMakingSkillRecipe(skillId)
                || isCommonSkill(skillId)
                || isNoviceSkill(skillId)
                || isFieldAttackObjSkill(skillId)) {
            return false
        }
        if (isPreFourthNeedMasterLevelSkill(skillId)) {
            return true
        }
        val job = getSkillRootFromSkill(skillId)
        return isPreFourthNeedMasterLevelSkill(skillId) || !JobConstants.isBeastTamer(job)
                && (isAddedSpDualAndZeroSkill(skillId) || (JobConstants.getJobLevelForMasterSkillCheck(job) == 4 && !JobConstants.isZero(job)))
    }
    private fun isPreFourthNeedMasterLevelSkill(skillId: Int): Boolean {
        return skillId == 42120024
    }
    @JvmStatic
    fun isAddedSpDualAndZeroSkill(skillId: Int): Boolean {
        if (skillId > 101100101) {
            if (skillId > 101110203) {
                if (skillId == 101120104)
                    return true
                return skillId == 101120204
            } else {
                if (skillId == 101110203 || skillId == 101100201 || skillId == 101110102)
                    return true
                return skillId == 101110200
            }
        } else {
            if (skillId == 101100101)
                return true
            if (skillId > 4331002) {
                if (skillId == 4340007 || skillId == 4341004)
                    return true
                return skillId == 101000101
            } else {
                if (skillId == 4331002 || skillId == 4311003 || skillId == 4321006)
                    return true
                return skillId == 4330009
            }
        }
    }
    @JvmStatic
    fun getSkillRootFromSkill(skillId: Int): Int {
        var prefix = skillId / 10000
        if (prefix == 8000 || prefix == 8001) {
            prefix = skillId / 100
        }
        return prefix
    }
    @JvmStatic
    fun isFieldAttackObjSkill(skillId: Int): Boolean {
        if (skillId <= 0) {
            return false
        }
        var prefix = skillId / 10000
        if (prefix == 8000 || prefix == 8001) {
            prefix = skillId / 100
        }
        return prefix == 9500
    }
    private fun isNoviceSkill(skillId: Int): Boolean {
        var prefix = skillId / 10000
        if (skillId / 10000 == 8000) {
            prefix = skillId / 100
        }
        return JobConstants.isBeginnerJob(prefix)
    }
    private fun isCommonSkill(skillId: Int): Boolean {
        var prefix = skillId / 10000
        if (skillId / 10000 == 8000 || skillId / 10000 == 8001) {
            prefix = skillId / 100
        }
        return (prefix >= 800000 && prefix < 800100)
    }
    @JvmStatic
    fun isMakingSkillRecipe(recipeId: Int): Boolean {
        return recipeId > 92000000 && recipeId < 93000000 && ((recipeId % 10000) != 0)
    }
    @JvmStatic
    fun isUnionSkill(skillId: Int): Boolean {
        return skillId / 10000 == 7100
    }
    @JvmStatic
    fun isUnionMemberBonusSkill(skillId: Int): Boolean {
        return skillId / 1000 == 71000
    }
    @JvmStatic
    fun isUnionGridBonusSkill(skillId: Int): Boolean {
        return skillId / 1000 == 71004
    }
    @JvmStatic
    fun isIgnoreMasterLevel(skillId: Int): Boolean {
        // updated to v200.1
        when (skillId) {
            1120012, 1320011, 2121009, 2221009, 2321010, 3210015, 4110012, 4210012, 4340010, 4340012, 5120011, 5120012, 5220012, 5220014, 5221022, 5320007, 5321004, 5321006, 21120011, 21120014, 21120020, 21120021, 21121008, 22171069, 23120013, 23121008, 23121011, 33120010, 35120014, 51120000, 80001913, 152120003, 152120012, 152120013, 152121006, 152121010 -> return true
            else -> return false
        }
    }

    /** resources/data/keydown-skills.tsv: the held (key-down) skills, read once */
    private val KEYDOWN_SKILLS: Supplier<MutableSet<Int>> = DataTable.cached("keydown-skills", { t: DataTable ->
        val ids: MutableSet<Int> = HashSet<Int>()
        for (r in t.rows()) {
            ids.add(r.i("skill"))
        }
        ids
    })
    @JvmStatic
    fun isKeyDownSkill(skillId: Int): Boolean {
        return KEYDOWN_SKILLS.get().contains(skillId)
    }
    @JvmStatic
    fun isLunaSkill(skillId: Int): Boolean {
        return skillId == 11001126
                || skillId == 11100128
                || skillId == 11110128
                || skillId == 11111130
                || skillId == 11120117
                || skillId == 11121157
                || skillId == 11141100
    }
    @JvmStatic
    fun isSolarSkill(skillId: Int): Boolean {
        return skillId == 11001226
                || skillId == 11100228
                || skillId == 11110228
                || skillId == 11111230
                || skillId == 11120217
                || skillId == 11121257
                || skillId == 11141200
    }
    @JvmStatic
    fun isCooltimeOnCancelSkill(skillId: Int): Boolean {
        return skillId == FirePoison.ELEMENTAL_ADAPTATION_FP
                || skillId == Lethe.FORTIFY
                || skillId == IceLightning.ELEMENTAL_ADAPTATION_IL
                || skillId == Bishop.DIVINE_PROTECTION
                || skillId == NightWalker.DARKNESS_ASCENDING
                || skillId == Phantom.FINAL_FEINT
                || skillId == Shade.SUMMON_OTHER_SPIRIT
                || skillId == Luminous.SHADOW_SHELL
                || skillId == BlazeWizard.INFERNO_SPHERE
                || skillId == DarkKnight.CALAMITOUS_CYCLONE
                || skillId == AngelicBuster.SOUL_RESONANCE
                || skillId == Shade.SPIRIT_FRENZY
                || skillId == Shade.SPIRIT_INCARNATION
                || skillId == Jett.BACKUP_BEATDOWN
                || skillId == Blaster.BALLISTIC_HURRICANE
                || skillId == DemonAvenger.VITALITY_VEIL
                || skillId == Ark.ENDLESS_AGONY
                || skillId == Phantom.SHROUD_WALK
                || skillId == Phantom.TEMPEST

    }
    @JvmStatic
    fun isCooltimeOnStartSkill(skillId: Int): Boolean {
        return skillId == Hero.SWORD_ILLUSION || skillId == DemonSlayer.DEMON_BANE
                || skillId == Illium.CRYSTAL_IGNITION || skillId == Paladin.GRAND_GUARDIAN
                || skillId == Adele.AETHER_GUARD || skillId == Marksman.SURGE_BOLT
                || skillId == Shadower.SONIC_BLOW || skillId == DarkKnight.CALAMITOUS_CYCLONE
                || skillId == Lara.MOUNTAIN_EMBRACE
    }
    @JvmStatic
    fun getKeydownMPConInterval(skillId: Int): Int {
        var si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return 0
        }

        when (skillId) {
            Corsair.BULLET_BARRAGE -> return 1000
            Phantom.PHANTOMS_MARK -> return 5000
            DemonSlayer.DEMON_BANE -> return 4000
        }

        return si.getKeyDownConsumptionInterval()
    }
    @JvmStatic
    fun isEvanForceSkill(skillId: Int): Boolean {
        // the 272.3 magic writer's list (0x145AD7230): these magic attacks carry one more byte before the speed
        when (skillId) {
            Evan.DRAGON_DIVE_2, Evan.WIND_CIRCLE, Evan.DRAGON_FLASH, Evan.DRAGON_FLASH_2, Evan.DRAGON_FLASH_3, 22111017, 80001894, Evan.EARTH_CIRCLE, Evan.DRAGON_BREATH, Evan.THUNDER_CIRCLE, Evan.DRAGON_DIVE, Evan.DRAGON_SLAM, 400021012, 22201002, 22201003, 22201006, 22201007, 22201010, 22201011, 22200506, 22200507, 22201505, 500061041 -> return true /*Elemental Barrage*/
        }
        return false
    }
    @JvmStatic
    fun isDragonAction(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        when (skillId) {
            Evan.WIND_FLASH, Evan.WIND_FLASH_2, Evan.WIND_FLASH_3, Evan.DRAGON_FLASH, Evan.DRAGON_FLASH_2, Evan.DRAGON_FLASH_3, Evan.DRAGON_DIVE, Evan.DRAGON_DIVE_2, Evan.THUNDER_DIVE, Evan.THUNDER_DIVE_2, Evan.THUNDER_FLASH, Evan.THUNDER_FLASH_2, Evan.EARTH_BREATH, Evan.DRAGON_BREATH, Evan.WIND_BREATH, Evan.EARTH_DIVE, Evan.DRAGON_SLAM, Evan.WYRMKINGS_BREATH -> return true
        }
        if (si == null) {
            return false
        }
        return si.isDragonAction()
    }
    @JvmStatic
    fun getOriginalDragonSkill(skillId: Int): Int {
        when (skillId) {
            Evan.WIND_FLASH, Evan.WIND_FLASH_2, Evan.WIND_FLASH_3 -> return Evan.WIND_FLASH
            Evan.DRAGON_FLASH, Evan.DRAGON_FLASH_2, Evan.DRAGON_FLASH_3 -> return Evan.DRAGON_FLASH
            Evan.DRAGON_DIVE, Evan.DRAGON_DIVE_2 -> return Evan.DRAGON_DIVE
            Evan.THUNDER_DIVE, Evan.THUNDER_DIVE_2 -> return Evan.THUNDER_DIVE
            Evan.THUNDER_FLASH, Evan.THUNDER_FLASH_2 -> return Evan.THUNDER_FLASH
        }
        return skillId
    }
    @JvmStatic
    fun isSuperNovaSkill(skillID: Int): Boolean {
        return skillID == 4221052 || skillID == 65121052
                || skillID == 4241013 /*HEXA Shadow Veil*/
                || skillID == 65141005; /*HEXA Supreme Supernova*/
    }

    /** 272: melee requests that send an orb id after the key-down int, in the grenade id's place (an orb count, 0 then 1) */
    @JvmStatic
    fun isKeyDownOrbSkill(skillID: Int): Boolean {
        return skillID == IceLightning.LIGHTNING_ORB || skillID == IceLightning.HEXA_LIGHTNING_ORB
    }
    @JvmStatic
    fun isRushBombSkill(skillID: Int): Boolean {
        // the client's is_rushbomb_skill (v265 0x1410443e0, v271 0x140ff2670, 272.3 0x1411E2120): melee/magic attacks of these carry the grenade id
        when (skillID) {
            2221012, 2241002, 5301001, 11101029, 12121001, 12141007, 14101028, 15101028, 15141009, 22140015, 22140024, 22200009, 31201001, 61111100, 61111218, 61141015, 61141017, 64101002, 64141032, 80002247, 80002300, 80011380, 80011386, 80011999, 101120200, 101120203, 101120205, 101141007, 101141010, 122001013, 400001018, 400021131, 400031003, 400031004, 400031036, 400031067, 400031068, 500001125, 500001126, 500001127, 500001128, 500001129, 500001130 -> return true
        }
        return false
    }
    private val FIRST_HEXA_CONVERSION_OVERDRIVE: Int = Job.HEXA_CONVERSION_OVERDRIVE_1
    private val LAST_HEXA_CONVERSION_OVERDRIVE: Int = 500001118
    private fun isHexaConversionOverdrive(skillID: Int): Boolean {
        return skillID >= FIRST_HEXA_CONVERSION_OVERDRIVE && skillID <= LAST_HEXA_CONVERSION_OVERDRIVE
    }
    private val HEXA_BRANCH_BASES: Supplier<MutableMap<Int, Int>> = DataTable.cached("hexa-branch-bases", { t: DataTable ->
        val bases: MutableMap<Int, Int> = HashMap<Int, Int>()
        for (r in t.rows()) {
            bases.put(r.i("skill"), r.i("base"))
        }
        bases
    })

    /**
    * The skill a HEXA skill replaces on the quickslot, whose cooldown the client keeps for it (hexa-branch-bases.tsv:
    * the 50000.img branch skills and the job HEXA skills the client maps). Returns the skill itself for any other id.
     */
    @JvmStatic
    fun getHexaBranchBaseSkill(skillID: Int): Int {
        return HEXA_BRANCH_BASES.get().getOrDefault(skillID, skillID)
    }

    /** Whether the skill is a HEXA skill the client keeps on its base skill's cooldown (hexa-branch-bases.tsv). */
    @JvmStatic
    fun isHexaBranchSkill(skillID: Int): Boolean {
        return getHexaBranchBaseSkill(skillID) != skillID
    }

    /**
    * The skill whose Skill.wz cooltime and level give a cooldown cast as this skill: a HEXA branch skill keeps its own
    * cooltime (HEXA Freud's Wisdom 360 s, Freud's Wisdom 25 s) on its base skill's key.
     */
    @JvmStatic
    fun getCooltimeTimeSkillID(skillID: Int): Int {

return if (isHexaBranchSkill(skillID)) skillID else getCorrectCooltimeSkillID(skillID)
    }

    /**
    * HEXA-boosted 5th job skills (500061xxx) that no job handler knows yet: the cast is handled as the 5th job skill
    * it replaces on the quickslot. Returns the skill itself when there is no such base.
     */
    @JvmStatic
    fun getHexaBoostBaseSkill(skillID: Int): Int {
        when (skillID) {
            500061012 -> return 400021068 /*Crystalline Spirit*/
            500061013 -> return 400051036 /*Infinity Spell*/
            500061014 -> return 400041048 /*Sage: Clone Rampage*/
            500061016 -> return 400031053 /*Silhouette Mirage*/
            500061018 -> return 400031037 /*Obsidian Barrier*/
            500061019 -> return 400031038 /*Obsidian Barrier (Deluge)*/
            500061020 -> return 400031039 /*Obsidian Barrier (Burst)*/
            500061021 -> return 400031040 /*Obsidian Barrier (Torrent)*/
            500061033 -> return 400031030 /*Gale Barrier*/
            500061036 -> return 400051007 /*Lightning Cascade*/
            500061041 -> return 400021012 /*Elemental Barrage*/
            500061046 -> return 400031007 /*Spirit of Elluel*/
            500061054 -> return 400011112 /*Revenant*/
            500061059 -> return 400041029 /*Core Overload*/
            500061062 -> return 400011015 /*Chrono Break*/
            500061065 -> return 400011109 /*Legacy Restoration*/
            500061066 -> return 400021099 /*Crystal Gate*/
            500061069 -> return 400021054 /*Spirit's Domain*/
            500061070 -> return 400051088 /*Soul Art: The Opened Gate*/
            500061071 -> return 400021138 /*[Focus] Awaken*/
            500061072 -> return 400021139 /*Nature's Grace*/
            500061074 -> return 400021142 /*Shine*/
            500061075 -> return 400021149 /*Savior's Circle*/
            500061081 -> return 400011026 /*Shogetsu Form*/
            else -> return skillID
        }
    }

    /** The skill a character holds for a boosted cast's base skill: the base itself, or the family skill for sub-casts */
    @JvmStatic
    fun getHexaBoostLearnedSkill(baseSkillID: Int): Int {
        when (baseSkillID) {
            Pathfinder.OBSIDIAN_BARRIER_DELUGE, Pathfinder.OBSIDIAN_BARRIER_BURST, Pathfinder.OBSIDIAN_BARRIER_TORRENT -> return Pathfinder.OBSIDIAN_BARRIER_NONE
            else -> return baseSkillID
        }
    }

    /** First id and span of the HEXA-boosted skills (5000610xx): their skill info only exists for characters that learned them */
    private val HEXA_BOOST_SKILL_BASE: Int = 500061000
    private val HEXA_BOOST_SKILL_SPAN: Int = 1000

    /** The skill a key casts to run as baseSkillID: its learned HEXA boost (getHexaBoostBaseSkill), else itself. */
    @JvmStatic
    fun getHexaBoostKeySkill(baseSkillID: Int, learned: IntPredicate): Int {
        for (id in HEXA_BOOST_SKILL_BASE until HEXA_BOOST_SKILL_BASE + HEXA_BOOST_SKILL_SPAN) {
            if (id != baseSkillID && getHexaBoostBaseSkill(id) == baseSkillID && learned.test(id)) {
                return id
            }
        }
        return baseSkillID
    }
    @JvmStatic
    fun isHexaBoostSkill(skillID: Int): Boolean {
        return skillID >= HEXA_BOOST_SKILL_BASE && skillID < HEXA_BOOST_SKILL_BASE + HEXA_BOOST_SKILL_SPAN
    }

    /** Attacks that carry the key-down int after the skill-use info (client 0x140f96f10, plus the special melee writer's ids) */
    @JvmStatic
    fun isAttackKeyDownSkill(skillID: Int): Boolean {
        when (skillID) {
            2221011, 2221052, 2241005, 3101008, 3111013, 3121020, 3141000, 3141001, 3141004, 3201012, 4341002, 5221004, 5241000, 5241001, 12001020, 12100020, 12110020, 12120006, 12120018, 12141000, 12141003, 13121001, 13141000, 14121004, 20041226, 21121029, 21141004, 22171083, 23121000, 23141000, 24121000, 24121005, 24141000, 24141001, 25121030, 27101202, 27111100, 30021238, 31001000, 31101000, 31111005, 31211001, 35101002, 35110017, 35141003, 36101001, 36121000, 36141014, 37121052, 60011216, 64001000, 64001007, 64001008, 64121002, 80001389, 80001390, 80001391, 80001392, 80001587, 80001629, 80001836, 80001887, 80002458, 80002685, 80002780, 80002785, 80003075, 80003076, 80003077, 80003087, 80003302, 80003370, 80003616, 80003668, 80003669, 80003689, 80011362, 80011366, 80011371, 80011381, 80011382, 80011387, 80004202, 95001001, 101110101, 101110102, 101141015, 131001004, 131001008, 131001020, 131001021, 142111005, 161001003, 400011028, 400011072, 400011091, 400021061, 400041006, 400041009, 3011004, 3300002, 3321003, 3341004, 3341005, 14110034, 14110035, 14141009, 14141010, 31241001, 61141006, 61141007, 152141000, 152141001, 3321035, 3321036, 3321038, 3321040, 3341010, 3341011, 3341013, 3341015, 27141500, 5341504, 31241506, 61141503, 61141504, 80004341, 80013011, 151141503, 33121000, 33141000, 63121006, 63121008, 63121040, 63121140, 63141004, 63141026, 63141126, 65121003, 80003362, 80003966, 80012875, 80012880, 122001003, 122001007, 151121004, 154121002, 154141010, 154141500, 155111306, 155121341, 155141029, 161121000, 161141000, 164121042, 164141500, 164141502, 172121004, 175121003, 175141006, 400011068, 400011110, 400011111, 400011153, 400011176, 400021041, 400021049, 400021072, 400021086, 400031024, 400031061, 400031065, 400031072, 400041007, 400041039, 400041059, 400051041, 400051046, 400051070, 400051078, 400051334 -> return true /*Abyssal Recall*/
        }
        return false
    }
    @JvmStatic
    fun isChangeFieldWithOwnerSummon(summon: Summon): Boolean {
        when (summon.getSkillID()) {
            BattleMage.GRIM_HARVEST, Ren.THOUSAND_BLOSSOM_FLURRY, Ren.HEARTBOUND_VERSE_FALLING_FLOWER -> return true
            DawnWarrior.SOUL_ECLIPSE -> return false
        }

        return summon.getMoveAbility().changeFieldWithOwner()
    }
    @JvmStatic
    fun isZeroSkill(skillID: Int): Boolean {
        val prefix = getPrefix(skillID)
        // as the client (0x141063440): every 101xx book counts, HEXA 10114 included
        return prefix == 10000 || (prefix >= 10100 && prefix < 10200)
    }
    @JvmStatic
    fun isPhantomSkill(skillID: Int): Boolean {
        val prefix = getPrefix(skillID)
        return prefix == 2400 || prefix == 2410 || prefix == 2411 || prefix == 2412
    }
    @JvmStatic
    fun isUsercloneSummonedAbleSkill(skillID: Int): Boolean {
        // the client's list (v271 0x140577850, 272.3 0x1412040A0, used by every attack writer): these attacks carry an extra int
        when (skillID) {
            11111130, 11111230, 14001020, 14101020, 14101021, 14101028, 14101029, 14111020, 14111021, 14120045, 14121001, 14121002, 14141000, 14141001, 14141002, 14141003, 23001000, 23100004, 23101000, 23101001, 23101007, 23110006, 23111000, 23111001, 23111002, 23111003, 23120013, 23121000, 23121002, 23121003, 23121011, 23121052, 23141000, 23141003, 23141004, 23141005, 23141006, 23141007, 23141008, 23141009, 23141010, 23141011, 23141012, 23141507, 23141508, 23141509, 101000100, 101000101, 101000200, 101000201, 101001100, 101001200, 101100100, 101100101, 101100200, 101100201, 101101100, 101101200, 101110101, 101110102, 101110104, 101110200, 101110202, 101110203, 101111100, 101111200, 101120100, 101120102, 101120104, 101120200, 101120201, 101120202, 101120204, 101121100, 101121200, 101141000, 101141001, 101141003, 101141006, 101141007, 101141008, 101141009, 101141014, 101141015, 101141016, 101141017, 101141019, 101141021, 101141022, 101141023, 101141024, 101141026, 101141027, 101141029, 101141030, 101141031, 131001000, 131001001, 131001002, 131001003, 131001004, 131001005, 131001008, 131001010, 131001011, 131001012, 131001013, 131001101, 131001102, 131001103, 131001104, 131001108, 131001113, 131001208, 131001213, 131001313, 131002010, 400031024, 400041059, 400041060 -> return true /*Rapid Throw*/
        }
        return false
    }
    @JvmStatic
    fun isNoconsumeUsebulletMeleeAttack(skillID: Int): Boolean {
        return skillID == 14121052 || skillID == 14121003 || skillID == 14000028 || skillID == 14000029
    }
    @JvmStatic
    fun isScreenCenterAttackSkill(skillID: Int): Boolean {
        when (skillID) {
            80001431, 80011562, 100001283, 21121057, 13121052, 14121052, 15121052, 13141005, 14141018, 15141007, 101141033 -> return true /*HEXA Shadow Rain*/
        }
        return false
    }
    @JvmStatic
    fun getSkillIdByAtomSkillId(skillID: Int): Int {
        when (skillID) {
            AngelicBuster.SOUL_SEEKER_ATOM -> return AngelicBuster.SOUL_SEEKER
            FirePoison.MEGIDDO_FLAME_ATOM -> return FirePoison.MEGIDDO_FLAME
            Shadower.MESO_EXPLOSION_ATOM -> return Shadower.MESO_EXPLOSION
            NightLord.ASSASSIN_MARK_ATOM -> return NightLord.ASSASSINS_MARK
            NightLord.NIGHTLORD_MARK_ATOM -> return NightLord.NIGHT_LORD_MARK
            DemonAvenger.NETHER_SHIELD_ATOM -> return DemonAvenger.NETHER_SHIELD
            Phantom.ACE_IN_THE_HOLE_ATOM -> return Phantom.ACE_IN_THE_HOLE
            else -> return skillID
        }
    }
    @JvmStatic
    fun isForceAtomSkill(skillID: Int): Boolean {
        when (skillID) {
            Paladin.MIGHTY_MJOLNIR, FirePoison.MEGIDDO_FLAME_ATOM, FirePoison.DOT_PUNISHER, Archer.GUIDED_ARROW, BowMaster.QUIVER_CARTRIDGE_ATOM, BowMaster.ENCHANTED_QUIVER_ATOM, BowMaster.HEXA_QUIVER_CARTRIDGE_ATOM, BowMaster.INHUMAN_SPEED_2, BowMaster.QUIVER_BARRAGE_ATOM, BowMaster.SILHOUETTE_MIRAGE_ATTACK, Pathfinder.CARDINAL_DELUGE, Pathfinder.CARDINAL_DELUGE_AMPLIFICATION, Pathfinder.CARDINAL_DELUGE_ADVANCED, Pathfinder.HEXA_CARDINAL_DELUGE, Pathfinder.BOUNTIFUL_DELUGE, Pathfinder.HEXA_BOUNTIFUL_DELUGE, Pathfinder.SWARM_SHOT_ATOM, Pathfinder.BOUNTIFUL_BURST, Pathfinder.HEXA_BOUNTIFUL_BURST, Pathfinder.ANCIENT_ASTRA_DELUGE_ATOM, NightLord.ASSASSIN_MARK_ATOM, NightLord.NIGHTLORD_MARK_ATOM, NightLord.DARK_LORDS_OMEN, 4141004, Shadower.MESO_EXPLOSION_ATOM, BlazeWizard.ORBITAL_FLAME_ATOM, BlazeWizard.GREATER_ORBITAL_FLAME_ATOM, BlazeWizard.GRAND_ORBITAL_FLAME_ATOM, BlazeWizard.FINAL_ORBITAL_FLAME_ATOM, BlazeWizard.SAVAGE_FLAME_FOX_ATOM, WindArcher.TRIFLING_WIND_I, WindArcher.TRIFLING_WIND_II, WindArcher.TRIFLING_WIND_III, WindArcher.TRIFLING_WIND_ATOM_ENHANCED, WindArcher.TRIFLING_WIND_II_ATOM, WindArcher.TRIFLING_WIND_III_ENHANCED, WindArcher.STORM_BRINGER, WindArcher.GALE_BARRIER_ATOM, WindArcher.MERCILESS_WINDS, 500061034, NightWalker.SHADOW_BAT_ATOM, NightWalker.SHADOW_BAT_FROM_MOB_ATOM, NightWalker.HEXA_SHADOW_BAT_ATOM, NightWalker.HEXA_SHADOW_BAT_FROM_MOB_ATOM, Evan.MAGIC_DEBRIS, Evan.ENHANCED_MAGIC_DEBRIS, Phantom.CARTE_NOIR, Phantom.HEXA_CARTE_NOIR, Phantom.CARTE_BLANCHE, Phantom.LUCK_OF_THE_DRAW_ATOM, Phantom.ACE_IN_THE_HOLE_ATOM, Shade.FOX_SPIRITS_ATOM, DemonAvenger.NETHER_SHIELD_ATOM, BattleMage.GRIM_HARVEST, Mechanic.MOBILE_MISSILE_BATTERY, Mechanic.HOMING_BEACON_RESEARCH, Mechanic.ADV_HOMING_BEACON, Mechanic.HOMING_BEACON, Xenon.PINPOINT_SALVO, Xenon.PINPOINT_SALVO_REDESIGN_A, Xenon.PINPOINT_SALVO_REDESIGN_B, Xenon.PINPOINT_SALVO_PERFECT_DESIGN, Kaiser.BLADEFALL_ATTACK, Kaiser.BLADEFALL_ATTACK_FF, Kaiser.TEMPEST_BLADES_THREE, Kaiser.TEMPEST_BLADES_THREE_FF, Kaiser.TEMPEST_BLADES_FIVE, Kaiser.TEMPEST_BLADES_FIVE_FF, AngelicBuster.SOUL_SEEKER_ATOM, AngelicBuster.SOUL_SEEKER_EXPERT_ATOM, Illium.RADIANT_JAVELIN, Illium.RADIANT_JAVELIN_II, Illium.RADIANT_JAVELIN_ENHANCED, Illium.RADIANT_JAVELIN_II_SPLIT, Illium.RESONANT_WINGS_ATOM, Ark.IMPENDING_DEATH_ATOM, Ark.VENGEFUL_HATE, Ark.BASIC_CHARGE_DRIVE_ATOM, Ark.SCARLET_CHARGE_DRIVE_ATOM, Ark.GUST_CHARGE_DRIVE_ATOM, Ark.ABYSSAL_CHARGE_DRIVE_ATOM, HoYoung.CLONE_SEAL_ATTACK, HoYoung.BUTTERFLY_DREAM_ATT -> return true /*Others*/
            else -> return false
        }
    }
    @JvmStatic
    fun isAranFallingStopSkill(skillID: Int): Boolean {
        when (skillID) {
            21110028, 21120025, 21110026, 21001010, 21000006, 21000007, 21110022, 21110023, 80001925, 80001926, 80001927, 80001936, 80001937, 80001938 -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isWindSwing(skillId: Int): Boolean {
        return skillId == Lara.MANIFESTATION_WIND_SWING_ACTIVE_1
    }

    /** Areas whose packet carries the flip byte: exactly the client's list (272 0x14112d990). */
    @JvmStatic
    fun isFlipAffectAreaSkill(skillID: Int): Boolean {
        if (isSomeAreaAffectSkill(skillID)) {
            return true
        }
        when (skillID) {
            2141507, 2141508, 2141510, 4121015, 4221006, 64141506, 131001107, 131001207, 135001012, 152121041, 152141015, Pirate.PIRATES_BANNER, Pirate.HEXA_PIRATES_BANNER, Pirate.HEXA_PIRATES_BANNER_2, Pirate.HEXA_PIRATES_BANNER_3, 400041041 -> return true
        }
        return false
    }

    /** The client's inner list (272 0x14112cf40). */
    private fun isSomeAreaAffectSkill(skillID: Int): Boolean {
        when (skillID) {
            22200507, 35121052, 35141004, 35141005, 400020046, 400020051 -> return true
        }
        return false
    }
    @JvmStatic
    fun isShootSkillNotConsumingBullets(skillID: Int): Boolean {
        var job = skillID / 10000
        if (skillID / 10000 == 8000) {
            job = skillID / 100
        }
        when (skillID) {
            80001279, 80001914, 80001915, 80001880, 80001629, 33121052, 33101002, 14101006, 13101020, 1078 -> return true
            else -> return getDummyBulletItemIDForJob(job, 0, 0) > 0 || isShootSkillNotUsingShootingWeapon(skillID, false) || isFieldAttackObjSkill(skillID)
        }
    }
    private fun isShootSkillNotUsingShootingWeapon(skillID: Int, bySteal: Boolean): Boolean {
        if (bySteal || (skillID >= 80001848 && skillID <= 80001850)) {
            return true
        }
        when (skillID) {
            80001863, 80001880, 80001914, 80001915, 80001939, 101110204, 101110201, 101000202, 101100202, 80001858, 80001629, 80001829, 80001838, 80001856, 80001587, 80001418, 80001387, 61111215, 80001279, 61001101, 51121008, 51111007, 51001004, 36111010, 36101009, 31111005, 31111006, 31101000, 22110024, 22110014, 21120006, 21100007, 21110027, 21001009, 21000004, 5121013, 1078, 1079 -> return true
            else -> return false
        }
    }
    private fun getDummyBulletItemIDForJob(job: Int, subJob: Int, skillID: Int): Int {
        if (job / 100 == 35)
            return 2333000
        if (job / 10 == 53 || job == 501 || (job / 1000) == 0 && subJob == 2)
            return 2333001
        if (JobConstants.isMercedes(job))
            return 2061010
        if (JobConstants.isAngelicBuster(job))
            return 2333001
        // TODO:
//        if ( !JobConstants.isPhantom(job)
//                || !is_useable_stealedskill(skillID)
//                || (result = get_vari_dummy_bullet_by_cane(skillID), result <= 0) )
//        {
//            result = 0;
//        }
        return 0
    }
    @JvmStatic
    fun isKeydownSkillRectMoveXY(skillID: Int): Boolean {
        return skillID == 13111020 || skillID == 112111016
    }
    @JvmStatic
    fun isKeydownAreaMovingSkill(skillID: Int): Boolean {
        return skillID == 27101202; /*Pressure Void*/
    }
    @JvmStatic
    fun getLinkedSkillOfOriginal(skillID: Int): Int {
        when (skillID) {
            1214 -> return 80001151 /*Core Aura; Core Aura*/
            10000255 -> return 80000066 /*Cygnus Blessing (Warrior); Cygnus Blessing (Warrior)*/
            10000256 -> return 80000067 /*Cygnus Blessing (Magician); Cygnus Blessing (Magician)*/
            10000257 -> return 80000068 /*Cygnus Blessing (Bowman); Cygnus Blessing (Bowman)*/
            10000258 -> return 80000069 /*Cygnus Blessing (Thief); Cygnus Blessing (Thief)*/
            10000259 -> return 80000070 /*Cygnus Blessing (Pirate); Cygnus Blessing (Pirate)*/
            20000297 -> return 80000370 /*Combo Kill Blessing; Combo Kill Blessing*/
            20010294 -> return 80000369 /*Rune Persistence; Rune Persistence*/
            20021110 -> return 80001040 /*Elven Blessing; Elven Blessing*/
            20030204 -> return 80000002 /*Phantom Instinct; Phantom Instinct*/
            20040218 -> return 80000005 /*Light Wash; Light Wash*/
            20050286 -> return 80000169 /*Close Call; Close Call*/
            30000074 -> return 80000333 /*Spirit of Freedom (Magician); Spirit of Freedom (Magician)*/
            30000075 -> return 80000334 /*Spirit of Freedom (Bowman); Spirit of Freedom (Bowman)*/
            30000076 -> return 80000335 /*Spirit of Freedom (Pirate); Spirit of Freedom (Pirate)*/
            30000077 -> return 80000378 /*Spirit of Freedom (Warrior); Spirit of Freedom (Warrior)*/
            30010112 -> return 80000001 /*Fury Unleashed; Fury Unleashed*/
            30010241 -> return 80000050 /*Wild Rage; Wild Rage*/
            30020233 -> return 80000047 /*Hybrid Logic; Hybrid Logic*/
            40010001 -> return 80000003 /*Keen Edge; Keen Edge*/
            40020002 -> return 80000004 /*Elementalism (Link Skill); Elementalism*/
            50001214 -> return 80001140 /*Knight's Watch; Knight's Watch*/
            60000222 -> return 80000006 /*Iron Will; Iron Will*/
            60011219 -> return 80001155 /*Terms and Conditions; Terms and Conditions*/
            60020218 -> return 80000261 /*Unfair Advantage; Unfair Advantage*/
            100000271 -> return 80000110 /*Rhinne's Blessing; Rhinne's Blessing*/
            110000800 -> return 80010006 /*Focus Spirit; Focus Spirit*/
            140000292 -> return 80000188 /*Judgment; Judgment*/
            150000017 -> return 80000268 /*Tide of Battle; Tide of Battle*/
            150010241 -> return 80000514 /*Solus; Solus*/
            160000001 -> return 80000609 /*Bravado; Bravado*/
            Adele.NOBLE_FIRE_ORIGIN -> return Adele.NOBLE_FIRE_LINKED /*Noble Fire; Noble Fire*/
            Lara.NATURE_FRIEND_ORIGIN -> return Lara.NATURE_FRIEND_ORIGIN
            Kain.PRIOR_PREPARATION_ORIGIN -> return Kain.PRIOR_PREPARATION_LINKED /*Time to Prepare; Time to Prepare*/
            252 -> return 80002759 /*Invincible Belief (Hero); Invincible Belief (Hero)*/
            253 -> return 80002760 /*Invincible Belief (Paladin); Invincible Belief (Paladin)*/
            254 -> return 80002761 /*Invincible Belief (Dark Knight); Invincible Belief (Dark Knight)*/
            255 -> return 80002763 /*Empirical Knowledge (Fire Poison); Empirical Knowledge (Fire Poison)*/
            256 -> return 80002764 /*Empirical Knowledge (Ice Lightning); Empirical Knowledge (Ice Lightning)*/
            257 -> return 80002765 /*Empirical Knowledge (Bishop); Empirical Knowledge (Bishop)*/
            258 -> return 80002767 /*Adventurer's Curiosity (BowMaster); Adventurer's Curiosity (BowMaster)*/
            259 -> return 80002768 /*Adventurer's Curiosity (Marksman); Adventurer's Curiosity (Marksman)*/
            260 -> return 80002769 /*Adventurer's Curiosity (PathFinder); Adventurer's Curiosity (PathFinder)*/
            261 -> return 80002771 /*Thief's Cunning (Night Lord); Thief's Cunning (Night Lord)*/
            262 -> return 80002772 /*Thief's Cunning (Shadower); Thief's Cunning (Shadower)*/
            263 -> return 80002773 /*Thief's Cunning (Dual Blade); Thief's Cunning (Dual Blade)*/
            264 -> return 80002775 /*Pirate Blessing (Buccaneer); Pirate Blessing (Buccaneer)*/
            265 -> return 80002776 /*Pirate Blessing (Corsair); Pirate Blessing (Corsair)*/
            110 -> return 80000000 /*Pirate Blessing (Cannoneer); Pirate Blessing (Cannoneer)*/
        }
        return 0
    }
    @JvmStatic
    fun getOriginalOfLinkedSkill(skillID: Int): Int {
        when (skillID) {
            80000001 -> return 30010112 /*Fury Unleashed; Fury Unleashed*/
            80000002 -> return 20030204 /*Phantom Instinct; Phantom Instinct*/
            80000003 -> return 40010001 /*Keen Edge; Keen Edge*/
            80000004 -> return 40020002 /*Elementalism; Elementalism (Link Skill)*/
            80000005 -> return 20040218 /*Light Wash; Light Wash*/
            80000006 -> return 60000222 /*Iron Will; Iron Will*/
            80000047 -> return 30020233 /*Hybrid Logic; Hybrid Logic*/
            80000050 -> return 30010241 /*Wild Rage; Wild Rage*/
            80000066 -> return 10000255 /*Cygnus Blessing (Warrior); Cygnus Blessing (Warrior)*/
            80000067 -> return 10000256 /*Cygnus Blessing (Magician); Cygnus Blessing (Magician)*/
            80000068 -> return 10000257 /*Cygnus Blessing (Bowman); Cygnus Blessing (Bowman)*/
            80000069 -> return 10000258 /*Cygnus Blessing (Thief); Cygnus Blessing (Thief)*/
            80000070 -> return 10000259 /*Cygnus Blessing (Pirate); Cygnus Blessing (Pirate)*/
            80000110 -> return 100000271 /*Rhinne's Blessing; Rhinne's Blessing*/
            80000169 -> return 20050286 /*Close Call; Close Call*/
            80000188 -> return 140000292 /*Judgment; Judgment*/
            80000261 -> return 60020218 /*Unfair Advantage; Unfair Advantage*/
            80000268 -> return 150000017 /*Tide of Battle; Tide of Battle*/
            80000333 -> return 30000074 /*Spirit of Freedom (Magician); Spirit of Freedom (Magician)*/
            80000334 -> return 30000075 /*Spirit of Freedom (Bowman); Spirit of Freedom (Bowman)*/
            80000335 -> return 30000076 /*Spirit of Freedom (Pirate); Spirit of Freedom (Pirate)*/
            80000369 -> return 20010294 /*Rune Persistence; Rune Persistence*/
            80000370 -> return 20000297 /*Combo Kill Blessing; Combo Kill Blessing*/
            80000378 -> return 30000077 /*Spirit of Freedom (Warrior); Spirit of Freedom (Warrior)*/
            80000514 -> return 150010241 /*Solus; Solus*/
            80001040 -> return 20021110 /*Elven Blessing; Elven Blessing*/
            80001140 -> return 50001214 /*Knight's Watch; Knight's Watch*/
            80001151 -> return 1214 /*Core Aura; Core Aura*/
            80001155 -> return 60011219 /*Terms and Conditions; Terms and Conditions*/
            80010006 -> return 110000800 /*Focus Spirit; Focus Spirit*/
            80000609 -> return 160000001 /*Bravado; Bravado*/
            80010343 -> return 180000001 /*Guiding Stars*/
            80010473 -> return 180010001 /*Guiding Stars*/
            Adele.NOBLE_FIRE_LINKED -> return Adele.NOBLE_FIRE_ORIGIN
            80002759 -> return 252 /*Invincible Belief (Hero); Invincible Belief (Hero)*/
            80002760 -> return 253 /*Invincible Belief (Paladin); Invincible Belief (Paladin)*/
            80002761 -> return 254 /*Invincible Belief (Dark Knight); Invincible Belief (Dark Knight)*/
            80002763 -> return 255 /*Empirical Knowledge (Fire Poison); Empirical Knowledge (Fire Poison)*/
            80002764 -> return 256 /*Empirical Knowledge (Ice Lightning); Empirical Knowledge (Ice Lightning)*/
            80002765 -> return 257 /*Empirical Knowledge (Bishop); Empirical Knowledge (Bishop)*/
            80002767 -> return 258 /*Adventurer's Curiosity (BowMaster); Adventurer's Curiosity (BowMaster)*/
            80002768 -> return 259 /*Adventurer's Curiosity (Marksman); Adventurer's Curiosity (Marksman)*/
            80002769 -> return 260 /*Adventurer's Curiosity (PathFinder); Adventurer's Curiosity (PathFinder)*/
            80002771 -> return 261 /*Thief's Cunning (Night Lord); Thief's Cunning (Night Lord)*/
            80002772 -> return 262 /*Thief's Cunning (Shadower); Thief's Cunning (Shadower)*/
            80002773 -> return 263 /*Thief's Cunning (Dual Blade); Thief's Cunning (Dual Blade)*/
            80002775 -> return 264 /*Pirate Blessing (Buccaneer); Pirate Blessing (Buccaneer)*/
            80002776 -> return 265 /*Pirate Blessing (Corsair); Pirate Blessing (Corsair)*/
            80000000 -> return 110 /*Pirate Blessing (Cannoneer); Pirate Blessing (Cannoneer)*/
            Lara.NATURE_FRIEND_LINKED -> return Lara.NATURE_FRIEND_ORIGIN
            Kain.PRIOR_PREPARATION_LINKED -> return Kain.PRIOR_PREPARATION_ORIGIN /*Time to Prepare (Kain); Time to Prepare (Kain)*/
            else -> return 0
        }
    }
    @JvmStatic
    fun getLinkSkillByJob(job: Short): Int {
        if (JobConstants.isAngelicBuster(job.toInt())) { /*Terms and Conditions*/
            return 80001155
        } else if (JobConstants.isAran(job.toInt())) { /*Combo Kill Blessing*/
            return 80000370
        } else if (JobConstants.isArk(job.toInt())) { /*Solus*/
            return 80000514
        } else if (JobConstants.isBeastTamer(job.toInt())) { /*Focus Spirit*/
            return 80010006
        } else if (JobConstants.isCadena(job.toInt())) { /*Unfair Advantage*/
            return 80000261
        } else if (JobConstants.isDemonAvenger(job.toInt())) { /*Wild Rage*/
            return 80000050
        } else if (JobConstants.isDemonSlayer(job.toInt())) { /*Fury Unleashed*/
            return 80000001
        } else if (JobConstants.isShade(job.toInt())) { /*Close Call*/
            return 80000169
        } else if (JobConstants.isEvan(job.toInt())) { /*Rune Persistence*/
            return 80000369
        } else if (JobConstants.isHayato(job.toInt())) { /*Keen Edge*/
            return 80000003
        } else if (JobConstants.isIllium(job.toInt())) { /*Tide of Battle*/
            return 80000268
        } else if (JobConstants.isJett(job.toInt())) { /*Core Aura*/
            return 80001151
        } else if (JobConstants.isKaiser(job.toInt())) { /*Iron Will*/
            return 80000006
        } else if (JobConstants.isKanna(job.toInt())) { /*Elementalism*/
            return 80000004
        } else if (JobConstants.isKinesis(job.toInt())) { /*Judgment*/
            return 80000188
        } else if (JobConstants.isLuminous(job.toInt())) { /*Light Wash*/
            return 80000005
        } else if (JobConstants.isMercedes(job.toInt())) { /*Elven Blessing*/
            return 80001040
        } else if (JobConstants.isMihile(job.toInt())) { /*Knight's Watch*/
            return 80001140
        } else if (JobConstants.isPhantom(job.toInt())) { /*Phantom Instinct*/
            return 80000002
        } else if (JobConstants.isXenon(job.toInt())) { /*Hybrid Logic*/
            return 80000047
        } else if (JobConstants.isZero(job.toInt())) { /*Rhinne's blessing*/
            return 80000110
        } else if (JobConstants.isHoYoung(job.toInt())) { /*Bravado*/
            return 80000609
        } else if (JobConstants.isAdele(job.toInt())) { /*Noble Fire*/
            return Adele.NOBLE_FIRE_LINKED
        } else if (JobConstants.isLara(job.toInt())) {
            return Lara.NATURE_FRIEND_LINKED
        } else if (JobConstants.isKain(job.toInt())) { /*Time to Prepare*/
            return Kain.PRIOR_PREPARATION_LINKED
        } else if (JobConstants.isKhali(job.toInt())) { /*Innate Gift*/
            return 80003224
        } else if (JobConstants.isMoXuan(job.toInt())) { /*Qi Cultivation*/
            return 80011964
        } else if (JobConstants.isLynn(job.toInt())) { /*Focus Spirit*/
            return 80010006
        } else if (JobConstants.isSiaAstelle(job.toInt())) { /*Guiding Stars*/
            return 80010343
        } else if (JobConstants.isErelLight(job.toInt())) { /*Guiding Stars*/
            return 80010473
        }

        // KoC (Cygnus Blessing)
        else if (JobConstants.isDawnWarrior(job.toInt())) {
            return 80000066
        } else if (JobConstants.isBlazeWizard(job.toInt())) {
            return 80000067
        } else if (JobConstants.isWindArcher(job.toInt())) {
            return 80000068
        } else if (JobConstants.isNightWalker(job.toInt())) {
            return 80000069
        } else if (JobConstants.isThunderBreaker(job.toInt())) {
            return 80000070
        }

        // Resistance jobs (Spirit of Freedom)
        else if (JobConstants.isBlaster(job.toInt())) {
            return 80000378
        } else if (JobConstants.isBattleMage(job.toInt())) {
            return 80000333
        } else if (JobConstants.isWildHunter(job.toInt())) {
            return 80000334
        } else if (JobConstants.isMechanic(job.toInt())) {
            return 80000335
        }

        // Explorer
        else if (JobConstants.isHero(job.toInt())) {
            return 80002759
        } else if (JobConstants.isPaladin(job.toInt())) {
            return 80002760
        } else if (JobConstants.isDarkKnight(job.toInt())) {
            return 80002761
        } else if (JobConstants.isFirePoison(job.toInt())) {
            return 80002763
        } else if (JobConstants.isIceLightning(job.toInt())) {
            return 80002764
        } else if (JobConstants.isBishop(job.toInt())) {
            return 80002765
        } else if (JobConstants.isBowMaster(job.toInt())) {
            return 80002767
        } else if (JobConstants.isMarksman(job.toInt())) {
            return 80002768
        } else if (JobConstants.isPathFinder(job.toInt())) {
            return 80002769
        } else if (JobConstants.isNightLord(job.toInt())) {
            return 80002771
        } else if (JobConstants.isShadower(job.toInt())) {
            return 80002772
        } else if (JobConstants.isDualBlade(job.toInt())) {
            return 80002773
        } else if (JobConstants.isBuccaneer(job.toInt())) {
            return 80002775
        } else if (JobConstants.isCorsair(job.toInt())) {
            return 80002776
        } else if (JobConstants.isCannonShooter(job.toInt())) {
            return 80000000
        }
        return 0
    }
    @JvmStatic
    fun isStackingLinkSkill(skillID: Int): Boolean {
        return getStackLinkSkill(skillID) != 0
    }
    @JvmStatic
    fun getMasterLevelForStackingLinkSkill(skillID: Int): Int {
        when (getStackLinkSkill(skillID)) {
            Job.INVINCIBLE_BELIEF, Job.EMPIRICAL_KNOWLEDGE, Job.ADVENTURERS_CURIOSITY, Job.THIEFS_CUNNING, Job.PIRATE_BLESSING, 80000055, 80000329, 80010486 -> return 3 /*Guiding Stars (Shine); v265 Skill.wz: each part goes to 3 (stacks 9 / 15 / 12)*/
        }
        return 0
    }
    @JvmStatic
    fun getMasterLevelForStackingLinkSkillUsingStackId(skillID: Int): Int {
        when (skillID) {
            Job.INVINCIBLE_BELIEF, Job.EMPIRICAL_KNOWLEDGE, Job.ADVENTURERS_CURIOSITY, Job.THIEFS_CUNNING, Job.PIRATE_BLESSING, 80000055, 80000329, 80010486 -> return 3 /*Guiding Stars (Shine)*/
        }
        return 0
    }
    @JvmStatic
    fun getStackLinkSkillMaxLv(skillId: Int): Int {
        var size = getIndividualsByStackLink(skillId).size
        if (size > 0) {
            return size * getMasterLevelForStackingLinkSkillUsingStackId(skillId)
        }
        return 3; /*just some default val*/
    }
    @JvmStatic
    fun getStackLinkSkill(skillID: Int): Int {
        when (skillID) {
            80002759, 80002760, 80002761 -> return Job.INVINCIBLE_BELIEF /*Empirical Knowledge*/
            80002763, 80002764, 80002765 -> return Job.EMPIRICAL_KNOWLEDGE /*Adventurer's Curiosity*/
            80002767, 80002768, 80002769 -> return Job.ADVENTURERS_CURIOSITY /*Thiefs Cunning*/
            80002771, 80002772, 80002773 -> return Job.THIEFS_CUNNING /*Pirate Blessing*/
            80000000, 80002775, 80002776 -> return Job.PIRATE_BLESSING /*Cygnus Blessing*/
            80000066, 80000067, 80000068, 80000069, 80000070 -> return 80000055 /*Spirit of Freedom*/
            80000378, 80000333, 80000334, 80000335 -> return 80000329 /*Guiding Stars: Sia Astelle and Erel Light*/
            80010343, 80010473 -> return 80010486
        }
        return 0
    }
    @JvmStatic
    fun isGlobalStackingLinkSkill(skillID: Int): Boolean {
        return getIndividualsByStackLink(skillID).size > 0
    }
    @JvmStatic
    fun getIndividualsByStackLink(skillID: Int): IntArray {
        when (skillID) {
            Job.INVINCIBLE_BELIEF -> return intArrayOf(80002759, 80002760, 80002761)
            Job.EMPIRICAL_KNOWLEDGE -> return intArrayOf(80002763, 80002764, 80002765)
            Job.ADVENTURERS_CURIOSITY -> return intArrayOf(80002767, 80002768, 80002769)
            Job.THIEFS_CUNNING -> return intArrayOf(80002771, 80002772, 80002773)
            Job.PIRATE_BLESSING -> return intArrayOf(80000000, 80002775, 80002776)
            80000055 -> return intArrayOf(80000066, 80000067, 80000068, 80000069, 80000070)
            80000329 -> return intArrayOf(80000378, 80000333, 80000334, 80000335)
            80010486 -> return intArrayOf(80010343, 80010473)
        }
        return intArrayOf()
    }
    @JvmStatic
    fun getOriginAndLinkByStackingLink(skillID: Int): MutableList<Int> {
        val skills: MutableList<Int> = ArrayList()
        for (skill in getIndividualsByStackLink(skillID)) {
            skills.add(skill)

            if (getOriginalOfLinkedSkill(skill) > 0) {
                skills.add(getOriginalOfLinkedSkill(skill))
            }
        }

        return skills
    }
    @JvmStatic
    fun getLinkSkillLevelByCharLevel(job: Short, level: Int): Int {
        // Zero Custom Link Skill Change
        if (JobConstants.isZero(job.toInt())) {
            if (level >= ZERO_LINK_SKILL_5_LEVEL) {
                return 5
            } else if (level >= ZERO_LINK_SKILL_4_LEVEL) {
                return 4
            } else if (level >= ZERO_LINK_SKILL_3_LEVEL) {
                return 3
            } else if (level >= ZERO_LINK_SKILL_2_LEVEL) {
                return 2
            } else if (level >= ZERO_LINK_SKILL_1_LEVEL) {
                return 1
            } else {
                return 0
            }
        }

        var res = 0
        if (level >= LINK_SKILL_3_LEVEL) {
            res = 3
        } else if (level >= LINK_SKILL_2_LEVEL) {
            res = 2
        } else if (level >= LINK_SKILL_1_LEVEL) {
            res = 1
        }
        return res
    }
    @JvmStatic
    fun isZeroAlphaSkill(skillID: Int): Boolean {
        return isZeroSkill(skillID) && skillID % 1000 / 100 == 2
    }
    @JvmStatic
    fun isZeroBetaSkill(skillID: Int): Boolean {
        return isZeroSkill(skillID) && skillID % 1000 / 100 == 1
    }
    @JvmStatic
    fun isLightmageSkill(skillID: Int): Boolean {
        var prefix = skillID / 10000
        if (prefix == 8000) {
            prefix = skillID / 100
        }
        return prefix / 100 == 27 || prefix == 2004
    }
    @JvmStatic
    fun isLarknessDarkSkill(skillID: Int): Boolean {
        return skillID != 20041222 && isLightmageSkill(skillID) && (skillID % 1000 >= 200 && skillID % 1000 < 300)
    }
    @JvmStatic
    fun isLarknessLightSkill(skillID: Int): Boolean {
        return skillID == 20041226 /*Spectral Light*/
                || skillID != 20041222 && isLightmageSkill(skillID) && (skillID % 1000 >= 100 && skillID % 1000 < 200)
    }
    @JvmStatic
    fun isEquilibriumSkill(skillID: Int): Boolean {
        return (skillID >= 20040219 && skillID <= 20040220) || (skillID % 1000 >= 300 && skillID % 1000 < 400)
    }
    @JvmStatic
    fun getAdvancedCountHyperSkill(skillId: Int): Int {
        when (skillId) {
            4121013, 4141000 -> return 4120051 /*HEXA Quad Star*/
            5321012 -> return 5320051
            else -> return 0
        }
    }
    @JvmStatic
    fun getAdvancedAttackCountHyperSkill(skillId: Int): Int {
        when (skillId) {
            1120017 -> return 1120051 /*Raging Blow; Raging Blow - Extra Strike*/
            1121008 -> return 1120051 /*Raging Blow; Raging Blow - Extra Strike*/
            1221009 -> return 1220048 /*Blast; Blast - Extra Strike*/
            1221011 -> return 1220050 /*Heaven's Hammer; Heaven's Hammer - Extra Strike*/
            2121006 -> return 2120048 /*Paralyze; Paralyze - Extra Strike*/
            2221006 -> return 2220048 /*Chain Lightning; Chain Lightning - Extra Strike*/
            3121015 -> return 3120048 /*Arrow Stream; Arrow Stream - Extra Strike*/
            3121020 -> return 3120051 /*Hurricane; Hurricane - Split Attack*/
            3221017 -> return 3220048 /*Piercing Arrow; Piercing Arrow - Extra Strike*/
            4221007 -> return 4220048 /*Boomerang Stab; Boomerang Stab - Extra Strike*/
            4331000 -> return 4340045 /*Bloody Storm; Bloody Storm - Extra Strike*/
            4341009 -> return 4340048 /*Phantom Blow; Phantom Blow - Extra Strike*/
            5121007 -> return 5120048 /*Octopunch; Octopunch - Extra Strike*/
            5121016 -> return 5120051 /*Buccaneer Blast; Buccaneer Blast - Extra Strike*/
            5121017 -> return 5120051 /*Double Blast; Buccaneer Blast - Extra Strike*/
            5121020 -> return 5120048 /*Octopunch; Octopunch - Extra Strike*/
            5221016 -> return 5220047 /*Brain Scrambler; Brain Scrambler - Extra Strike*/
            5321000 -> return 5320048 /*Cannon Bazooka; Cannon Bazooka - Extra Strike*/
            5321004 -> return 5320045 /*Support Monkey; Support Monkey - Extra Strike*/
            5721061 -> return 5720045 /*Backup Beatdown; Backup Beatdown - Extra Strike*/
            5721064 -> return 5720048 /*Planet Buster; Planet Buster - Extra Strike*/
            11121103 -> return 11120048 /*Crescent Divide; Divide and Pierce - Extra Strike*/
            11121203 -> return 11120048 /*Solar Pierce; Divide and Pierce - Extra Strike*/
            12000026 -> return 12120045 /*Orbital Flame; Orbital Flame - Split Attack*/
            12100028 -> return 12120045 /*Greater Orbital Flame; Orbital Flame - Split Attack*/
            12110028 -> return 12120045 /*Grand Orbital Flame; Orbital Flame - Split Attack*/
            12120010 -> return 12120045 /*Final Orbital Flame; Orbital Flame - Split Attack*/
            12120011 -> return 12120046 /*Blazing Extinction; Blazing Extinction - Add Attack*/
            14121002 -> return 14120045 /*Quintuple Star; Quintuple Star - Critical Chance*/
            15111022 -> return 15120045 /*Gale; Gale - Extra Strike*/
            15120003 -> return 15120045 /*Typhoon; Gale - Extra Strike*/
            15121002 -> return 15120048 /*Thunderbolt; Thunderbolt - Extra Strike*/
            21110020 -> return 21120047 /*Final Blow; Final Blow - Bonus*/
            21111021 -> return 21120047 /*Final Blow; Final Blow - Bonus*/
            21120006 -> return 21120049 /*Combo Tempest; Combo Tempest - Bonus*/
            21120022 -> return 21120066 /*Beyond Blade; Beyond Blade Barrage*/
            21121016 -> return 21120066 /*Beyond Blade; Beyond Blade Barrage*/
            21121017 -> return 21120066 /*Beyond Blade; Beyond Blade Barrage*/
            22140023 -> return 22170086 /*Thunder Flash; Rolling Thunder*/
            25121005 -> return 25120148 /*Spirit Claw; Spirit Claw - Extra Strike*/
            31121001 -> return 31120050 /*Demon Impact; Demon Impact - Extra Strike*/
            35121016 -> return 35120051 /*AP Salvo Plus; AP Salvo Plus - Extra Strike*/
            37110002 -> return 37120045 /*Hammer Smash; Aftershock Punch*/
            37120001 -> return 37120045 /*Shotgun Punch; Aftershock Punch*/
            41121001 -> return 41120044 /*Shinsoku; Shinsoku - Extra Strike*/
            41121002 -> return 41120050 /*Hitokiri Strike; Hitokiri Strike - Extra Strike*/
            41121018 -> return 41120048 /*Sudden Strike; Sudden Strike - Extra Strike*/
            41121021 -> return 41120048 /*Sudden Strike; Sudden Strike - Extra Strike*/
            42121000 -> return 42120043 /*Vanquisher's Charm; Vanquisher's Charm - Extra Strike*/
            51120057 -> return 51120058 /*Radiant Cross - Spread; Radiant Cross - Extra Strike*/
            51121007 -> return 51120051 /*Four-Point Assault; Four-Point Assault - Extra Strike*/
            51121008 -> return 51120048 /*Radiant Blast; Radiant Blast - Extra Strike*/
            51121009 -> return 51120058 /*Radiant Cross; Radiant Cross - Extra Strike*/
            61121100 -> return 61120045 /*Gigas Wave; Gigas Wave - Bonus Attack*/
            61121201 -> return 61120045 /*Gigas Wave; Gigas Wave - Bonus Attack*/
            65121007 -> return 65120051 /*Trinity; Trinity-Extra Strike*/
            65121008 -> return 65120051 /*Trinity; Trinity-Extra Strike*/
            65121101 -> return 65120051 /*Trinity; Trinity-Extra Strike*/
            112000003 -> return 112120044 /*Furious Strikes; Furious Strikes - Extra Strike*/
            112101009 -> return 112120048 /*Three-Point Pounce; Three-Point Pounce - Extra Strike*/
            112111004 -> return 112120050 /*Baby Bombers; Formation Attack - Spread*/
            112120000 -> return 112120053 /*Friend Launcher; Friend Launcher - Spread*/
            112120001 -> return 112120053 /*Friend Launcher 2; Friend Launcher - Spread*/
            112120002 -> return 112120053 /*Friend Launcher 3; Friend Launcher - Spread*/
            112120003 -> return 112120053 /*Friend Launcher 4; Friend Launcher - Spread*/
            152001001 -> return 152120032 /*Radiant Javelin; Javelin - Extra Strike*/
            152110004 -> return 152120032 /*Winged Javelin; Javelin - Extra Strike*/
            152120001 -> return 152120032 /*Radiant Javelin II; Javelin - Extra Strike*/
            152121004 -> return 152120035 /*Longinus Spear; Longinus - Extra Strike*/
            152121005 -> return 152120038 /*Crystal Skill - Deus; Deus - Extra Strike*/
            152121006 -> return 152120038 /*Crystal Skill - Deus; Deus - Extra Strike*/
            400010070 -> return 21120066 /*Fenrir Crash; Beyond Blade Barrage*/
            400011079 -> return 61120045 /*Draco Surge; Gigas Wave - Bonus Attack*/
            400011080 -> return 61120045 /*Draco Wave; Gigas Wave - Bonus Attack*/
            400011081 -> return 61120045 /*Draco Wave; Gigas Wave - Bonus Attack*/
            400011082 -> return 61120045 /*Draco Wave; Gigas Wave - Bonus Attack*/
            400051043 -> return 25120148 /*True Spirit Claw; Spirit Claw - Extra Strike; HEXA (6th job)*/
            1141000, 1141001 -> return 1120051 /*HEXA Raging Blow; Raging Blow - Extra Strike*/
            1241000 -> return 1220048 /*HEXA Blast; Blast - Extra Strike*/
            1241007, 1241010 -> return 1220050 /*HEXA Heaven's Hammer; Heaven's Hammer - Extra Strike*/
            1241003 -> return 1220058 /*HEXA Divine Charge; Divine Charge - Extra Strike*/
            2141000, 2141001, 2141002 -> return 2120048 /*HEXA Flame Sweep; Flame Sweep - Extra Strike*/
            2241000, 2241001 -> return 2220048 /*HEXA Chain Lightning; Chain Lightning - Extra Strike*/
            3141002, 3141003 -> return 3120048 /*HEXA Arrow Stream; Arrow Stream - Extra Strike*/
            3141000, 3141001 -> return 3120051 /*HEXA Hurricane: Shootout Mode; Hurricane - Split Attack*/
            3241005, 3241006, 3241007, 3241008, 3241009, 3241010, 3241011 -> return 3220048 /*HEXA Piercing Arrow; Piercing Arrow - Extra Strike*/
            3241000, 3241001, 3241002, 3241003, 3241004 -> return 3220051 /*Ultimate Snipe; Snipe - Extra Strike*/
            4141001 -> return 4120051 /*HEXA Quad Star; Quad Star - Extra Strike*/
            4241011 -> return 4220048 /*HEXA Cruel Stab; Cruel Stab - Extra Strike*/
            5141000, 5141002, 5141003 -> return 5120048 /*Super Octopunch; Octopunch - Extra Strike*/
            5141015 -> return 5120051 /*HEXA Hook Bomber; Hook Bomber - Extra Strike*/
            5241005, 5241006 -> return 5220047 /*Condemnation; Brain Scrambler - Extra Strike*/
            5341009 -> return 5320045 /*HEXA Support Monkey; Support Monkey - Extra Strike*/
            5341001 -> return 5320048 /*HEXA Cannon Bazooka; Cannon Bazooka - Extra Strike*/
            5341000 -> return 5320051 /*HEXA Cannon Barrage; Cannon Barrage - Extra Strike*/
            12141000, 12141001, 12141002, 12141003, 12141004, 12141005, 12141012, 12141014 -> return 12120045 /*HEXA Phoenix Drive; Orbital Flame - Split Attack*/
            12141008, 12141009 -> return 12120046 /*HEXA Blazing Extinction; Blazing Extinction - Add Attack*/
            13141004 -> return 13120048 /*HEXA Fairy Spiral; Fairy Spiral - Extra Strike*/
            15141006 -> return 15120045 /*HEXA Typhoon; Gale - Extra Strike*/
            15141003, 15141004 -> return 15120048 /*HEXA Thunderbolt; Thunderbolt - Extra Strike*/
            21141000, 21141001, 21141002 -> return 21120066 /*HEXA Beyond Blade; Beyond Blade Barrage*/
            25141000 -> return 25120148 /*HEXA Spirit Claw; Spirit Claw - Extra Strike*/
            31141000, 31141001 -> return 31120050 /*HEXA Demon Impact: Demon Chain; Demon Impact - Extra Strike*/
            35141001 -> return 35120051 /*HEXA AP Salvo Plus; AP Salvo Plus - Extra Strike*/
            37141009, 37141010, 37141011 -> return 37120045 /*HEXA Shotgun Punch; Punching Extra Strike*/
            41141004 -> return 41120044 /*HEXA Shinsoku; Shinsoku - Extra Strike*/
            41141007 -> return 41120050 /*HEXA Hitokiri Strike; Hitokiri Strike - Extra Strike*/
            42141004 -> return 42120043 /*HEXA Vanquisher's Charm; Vanquisher's Charm - Extra Strike*/
            51141000, 51141001 -> return 51120058 /*HEXA Radiant Cross - Assault; Radiant Cross - Extra Strike*/
            61141000, 61141001 -> return 61120045 /*HEXA Gigas Wave; Gigas Wave - Bonus Attack*/
            65141000 -> return 65120051 /*HEXA Trinity; Trinity-Extra Strike*/
            142140007 -> return 142120041 /*HEXA Kinetic Combo; Kinetic Combo - Extra Strike*/
            152141000, 152141002, 152141004, 152141005 -> return 152120032 /*HEXA Winged Enchanted Javelin; Javelin - Extra Strike*/
            152141014 -> return 152120035 /*HEXA Longinus Spear; Longinus - Extra Strike*/
            152141012, 152141013 -> return 152120038 /*HEXA Crystal Skill - Deus; Deus - Extra Strike*/
            154141001, 154141002 -> return 154120039 /*HEXA Arts: Crescentum; Arts - Extra Strike*/
            172141000 -> return 172120033 /*HEXA Strike; Strike - Extra Strike*/
            172141002 -> return 172120038 /*HEXA Sneak Attack; Sneak Attack - Extra Strike*/
            182141000 -> return 182120032 /*SHINE Ray; Marking - Extra Strike*/
            else -> return if (isDelugeSkill(skillId) || isBurstAttackingSkill(skillId) || isTorrentSkill(skillId) || isBurstSkill(skillId)) 3320030 else 0
        }
    }
    @JvmStatic
    fun isKinesisPsychicLockSkill(skillId: Int): Boolean {
        // v271 (Kinesis Redux) has no psychic-lock attack writer: no attack carries the per-mob lock ints
        return false
    }
    @JvmStatic
    fun isKinesisPsychicAreaSkill(skillId: Int): Boolean {
        // v271 has no psychic-area attack writer either
        return false
    }
    @JvmStatic
    fun isKinesisPsychicLockSkillExtraEncode(skillId: Int): Boolean {
        return false
    }
    @JvmStatic
    fun getActualSkillIDfromSkillID(skillID: Int): Int {
        when (skillID) {
            101120206 -> return 101120204 /*Zero - Severe Storm Break (Tile); Zero - Adv Storm Break*/
            Zero.HEXA_STORM_BREAK_FIELD -> return Zero.HEXA_STORM_BREAK
            4221016 -> return 4221014 /*Shadower - Assassinate 2; Shadower - Assassinate 1*/
            41121020 -> return 41121017 /*Hayato - Tornado Blade-Battoujutsu Link; Tornado Blade*/
            41121021 -> return 41121018 /*Hayato - Sudden Strike-Battoujutsu Link; Sudden Strike*/
            5121017 -> return 5121016 /*Bucc - Double Blast; Bucc - Buccaneer Blast*/
            5101014 -> return 5101012 /*Bucc - Energy Vortex; Bucc - Tornado Uppercut*/
            5121020 -> return 5121007 /*Bucc - Octopunch (Max Charge); Bucc - Octopunch*/
            5111013 -> return 5111002 /*Bucc - Hedgehog Buster; Bucc - Energy Burst*/
            5111015 -> return 5111012 /*Bucc - Static Thumper; Bucc - Static Thumper*/
            31011004, 31011005, 31011006, 31011007 -> return 31011000 /*DA - Exceed Double Slash Purple; DA - Exceed Double Slash 1*/
            31201007, 31201008, 31201009, 31201010 -> return 31201000 /*DA - Exceed Demon Strike Purple; DA - Exceed Demon Strike 1*/
            31211007, 31211008, 31211009, 31211010 -> return 31211000 /*DA - Exceed Lunar Slash Purple; DA - Exceed Lunar Slash 1*/
            31221009, 31221010, 31221011, 31221012 -> return 31221000 /*DA - Exceed Execution Purple; DA - Exceed Execution 1*/
            61120219 -> return 61001000 /*Kaiser - Dragon Slash (Final Form); Kaiser - Dragon Slash 1*/
            61111215 -> return 61001101 /*Kaiser - Flame Surge (Final Form); Kaiser - Flame Surge*/
            61111216 -> return 61101100 /*Kaiser - Impact Wave (Final Form); Kaiser - Impact Wave*/
            61111217 -> return 61101101 /*Kaiser - Piercing Blaze (Final Form); Kaiser - Piercing Blaze*/
            61111111 -> return 61111100 /*Kaiser - Wing Beat (Final Form); Kaiser - Wing Beat*/
            61111219 -> return 61111101 /*Kaiser - Pressure Chain (Final Form); Kaiser - Pressure Chain*/
            61121201 -> return 61121100 /*Kaiser - Gigas Wave (Final Form); Kaiser - Gigas Wave*/
            61121222 -> return 61121105 /*Kaiser - Inferno Breath (Final Form); Kaiser - Inferno Breath*/
            61121203 -> return 61121102 /*Kaiser - Dragon Barrage (Final Form); Kaiser - Dragon Barrage*/
            61121221 -> return 61121104 /*Kaiser - Blade Burst (Final Form); Kaiser - Blade Burst*/
            14101021 -> return 14101020 /*NW - Quint. Throw Finisher; NW - Quint. Throw*/
            14111021 -> return 14111020 /*NW - Quad Throw Finisher; NW - Quad Throw*/
            14121002 -> return 14121001 /*NW - Triple Throw Finisher; NW - Triple Throw*/
            Mercedes.STAGGERING_STRIKES -> return Mercedes.STUNNING_STRIKES
            AngelicBuster.SOUL_SEEKER_ATOM -> return AngelicBuster.SOUL_SEEKER
            65101006 -> return AngelicBuster.LOVELY_STING /*AB - Lovely Sting Explosion*/
            65121007, 65121008 -> return AngelicBuster.TRINITY
            WindArcher.HOWLING_GALE_2 -> return WindArcher.HOWLING_GALE_1
            else -> return skillID
        }
    }
    @JvmStatic
    fun getKaiserGaugeIncrementBySkill(skillID: Int): Int {
        val hashMapIncrement: MutableMap<Int, Int> = HashMap()
        hashMapIncrement.put(Kaiser.DRAGON_SLASH_1, 1)
        hashMapIncrement.put(Kaiser.DRAGON_SLASH_2, 3)
        hashMapIncrement.put(Kaiser.DRAGON_SLASH_3, 4)
        hashMapIncrement.put(Kaiser.DRAGON_SLASH_1_FINAL_FORM, 1)

        hashMapIncrement.put(Kaiser.FLAME_SURGE, 2)
        hashMapIncrement.put(Kaiser.FLAME_SURGE_FINAL_FORM, 2)

        hashMapIncrement.put(Kaiser.IMPACT_WAVE, 5)
        hashMapIncrement.put(Kaiser.IMPACT_WAVE_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.PIERCING_BLAZE, 5)
        hashMapIncrement.put(Kaiser.PIERCING_BLAZE_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.WING_BEAT, 2)
        hashMapIncrement.put(Kaiser.WING_BEAT_FINAL_FORM, 1)

        hashMapIncrement.put(Kaiser.PRESSURE_CHAIN, 8)
        hashMapIncrement.put(Kaiser.PRESSURE_CHAIN_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.GIGA_WAVE, 8)
        hashMapIncrement.put(61141000, 8); /*HEXA Gigas Wave*/
        hashMapIncrement.put(Kaiser.GIGA_WAVE_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.INFERNO_BREATH, 14)
        hashMapIncrement.put(61141009, 14); /*HEXA Inferno Breath*/
        hashMapIncrement.put(61141011, 14); /*HEXA Enhanced Inferno Breath*/
        hashMapIncrement.put(Kaiser.INFERNO_BREATH_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.DRAGON_BARRAGE, 6)
        hashMapIncrement.put(Kaiser.DRAGON_BARRAGE_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.BLADE_BURST, 6)
        hashMapIncrement.put(61141002, 6); /*HEXA Blade Burst*/
        hashMapIncrement.put(Kaiser.BLADE_BURST_FINAL_FORM, 0)

        hashMapIncrement.put(Kaiser.TEMPEST_BLADES_FIVE, 15)
        hashMapIncrement.put(Kaiser.TEMPEST_BLADES_FIVE_FF, 0)

        hashMapIncrement.put(Kaiser.TEMPEST_BLADES_THREE, 15)
        hashMapIncrement.put(Kaiser.TEMPEST_BLADES_THREE_FF, 0)

        return hashMapIncrement.getOrDefault(skillID, 0)
    }
    @JvmStatic
    fun isEvanFusionSkill(skillID: Int): Boolean {
        when (skillID) {
            Evan.WIND_FLASH, Evan.WIND_FLASH_2, Evan.WIND_FLASH_3, Evan.THUNDER_FLASH, 22140015, 22140024, Evan.THUNDER_FLASH_2, 22170065, 22170066, 22170067, 22170094, 22201004, 22201005, 22200008, 22200009, 22200012, 22200013, 22200014 -> return true /*HEXA Wind Breath*/
            else -> return false
        }
    }
    @JvmStatic
    fun isShikigamiHauntingSkill(skillID: Int): Boolean {
        when (skillID) {
            80001850, 42001000, 42001005, 42001006, 40021185, 80011067 -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isStealableSkill(skillID: Int): Boolean {
        // TODO
        return false
    }
    @JvmStatic
    fun getLinkedSkill(skillID: Int): Int {
        when (skillID) {
            Zero.STORM_BREAK_INIT -> return Zero.STORM_BREAK
            Zero.ADV_STORM_BREAK_SHOCK_INIT -> return Zero.ADV_STORM_BREAK
        }
        return skillID
    }
    @JvmStatic
    fun isPassiveSkill_NoPsdSkillsCheck(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        return si != null && si.isPsd() || SkillConstants.isPsd(skillId)
    }
    private fun isPsd(skillId: Int): Boolean {
        // for (mostly old) skills that aren't specified as passives in wz
        return skillId == 3000001 || SkillConstants.isMultilateral(skillId) ||
                skillId == FirePoison.BURNING_MAGIC ||
                skillId == 20010294 || skillId == 80000369 || /*Evan Link Skills*/
                isBasicStatUpSkill(skillId)
    }

    /** v265 Maple Warrior and its class copies: a passive "AP-invested stats +basicStatUp%", the cast is only a visual */
    @JvmStatic
    fun isBasicStatUpSkill(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        return si != null && si.getValue(SkillStat.basicStatUp, 1) > 0
    }
    @JvmStatic
    fun isPassiveSkill(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)

        when (skillId) {
            80000299, 80000300, 80000301, 80000302, 80000303, 80000304, Mechanic.ROBOT_MASTERY -> return true
        }

        return SkillConstants.isPsd(skillId) || (si != null && si.isPsd() && si.getPsdSkills().size == 0)
    }
    @JvmStatic
    fun isHyperstatSkill(skillID: Int): Boolean {
        return HYPER_STAT_SKILLS.contains(skillID)
    }
    @JvmStatic
    fun getTotalHyperStatSpByLevel(curLevel: Short): Int {
        var sp = 0
        for (level in 140..curLevel) {
            sp += getHyperStatSpByLv(level.toShort())
        }
        return sp
    }
    @JvmStatic
    fun getHyperStatSpByLv(level: Short): Int {
        return 3 + ((level - 140) / 10)
    }
    @JvmStatic
    fun getNeededSpForHyperStatSkill(lv: Int): Int {
        when (lv) {
            1 -> return 1
            2 -> return 2
            3 -> return 4
            4 -> return 8
            5 -> return 10
            6 -> return 15
            7 -> return 20
            8 -> return 25
            9 -> return 30
            10 -> return 35
            11 -> return 50
            12 -> return 65
            13 -> return 80
            14 -> return 95
            15 -> return 110
            else -> return 0
        }
    }
    @JvmStatic
    fun getTotalNeededSpForHyperStatSkill(lv: Int): Int {
        when (lv) {
            1 -> return 1
            2 -> return 3
            3 -> return 7
            4 -> return 15
            5 -> return 25
            6 -> return 40
            7 -> return 60
            8 -> return 85
            9 -> return 115
            10 -> return 150
            11 -> return 200
            12 -> return 265
            13 -> return 345
            14 -> return 440
            15 -> return 550
            else -> return 0
        }
    }
    @JvmStatic
    fun isUnregisteredSkill(skillID: Int): Boolean {
        var prefix = skillID / 10000
        if (prefix == 8000) {
            prefix = skillID / 100
        }
        return prefix != 9500 && skillID / 10000000 == 9
    }
    @JvmStatic
    fun isHomeTeleportSkill(skillId: Int): Boolean {
        when (skillId) {
            Warrior.MAPLE_RETURN, Pathfinder.RETURN_TO_PARTEM, BladeMaster.RETURN, DawnWarrior.IMPERIAL_RECALL, Mihile.IMPERIAL_RECALL, Aran.RETURN_TO_RIEN, Evan.BACK_TO_NATURE, Phantom.TO_THE_SKIES, Demon.SECRET_ASSEMBLY, Xenon.PROMESSA_ESCAPE, Lethe.SENESCHALS_SUMMONS, Hayato.RETURN_OF_THE_FIVE_PLANETS, Kanna.RETURN_OF_THE_FIVE_PLANETS, Kaiser.GUARDIANS_RETURN, AngelicBuster.DAY_DREAMER, Cadena.BACK_TO_HQ, Illium.SHELTER_RETURN, Adele.ARTISTIC_RECALL, BeastTamer.HOMEWARD_BOUND, Kinesis.RETURN_KINESIS, Zero.TEMPLE_RECALL, HoYoung.BLUE_CLOUD_VALLEY_RETURN, Ren.RETURN_TO_SERPENT_HEARTWATERS, MoXuan.RETURN_TO_XUANSHAN, 80001040 -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isArmorPiercingSkill(skillId: Int): Boolean {
        when (skillId) {
            3120017, 95001000, 3120008, 3100001, 3100010 -> return false
            else -> return true
        }
    }
    @JvmStatic
    fun getBaseSpByLevel(level: Short): Int {

return if (level > 140) 0 else if (level > 130) 6 else if (level > 120) 5 else if (level > 110) 4 else 3
    }

    /**
    * The levels that give a passive Hyper Skill point with the {@link ServerFeatures.Feature#HYPER_SP_EVERY_PASSIVE}
    * setting: 9, one for each of a class's 9 passive hyper skills, every 15 levels from 140 and the last at 255. All
    * are multiples of 5, as the client's Hyper Skill window asks per 5 levels ({@link #getHyperPassiveSkillSpByLv(Char, int)}).
    * Points are per class: the class's learned hyper skills use them, so a rebirth into the same class gets none.
     */
    @JvmField
    val PASSIVE_HYPER_SP_LEVELS: ShortArray = shortArrayOf(
        140, 155, 170, 185, 200, 215, 230, 245, 255
    )
    /** GMS v272's 5 passive Hyper Skill points, the 5 passives SP Auto-Assign fills. */
    @JvmField
    val GMS_PASSIVE_HYPER_SP_LEVELS: ShortArray = shortArrayOf(
        140, 150, 165, 180, 190
    )
    private fun passiveHyperSpLevels(chr: Char): ShortArray {

return if (ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.HYPER_SP_EVERY_PASSIVE)) PASSIVE_HYPER_SP_LEVELS else GMS_PASSIVE_HYPER_SP_LEVELS
    }
    @JvmStatic
    fun getTotalPassiveHyperSpByLevel(chr: Char, level: Short): Int {
        var sp = 0
        for (l in passiveHyperSpLevels(chr)) {
            if (level >= l) {
                sp++
            }
        }
        return sp
    }
    @JvmStatic
    fun getTotalActiveHyperSpByLevel(level: Short): Int {

return if (level >= ACTIVE_HYPER_SKILL_3) 3 else if (level >= ACTIVE_HYPER_SKILL_2) 2 else if (level >= ACTIVE_HYPER_SKILL_1) 1 else 0
    }
    @JvmStatic
    fun isGuildSkill(skillID: Int): Boolean {
        var prefix = skillID / 10000
        if (prefix == 8000) {
            prefix = skillID / 100
        }
        return prefix == 9100
    }
    @JvmStatic
    fun isGuildContentSkill(skillID: Int): Boolean {
        return (skillID >= GUILD_SKILL_BASE && skillID <= GUILD_SKILL_END) || (skillID >= GUILD_SKILL_BASE_2 && skillID <= GUILD_SKILL_END_2)
    }
    @JvmStatic
    fun isGuildNoblesseSkill(skillID: Int): Boolean {
        return skillID >= GUILD_NOBLESSE_BASE && skillID <= GUILD_NOBLESSE_END
    }
    @JvmStatic
    fun isNoDisposeSkill(skillID: Int): Boolean {
        when (skillID) {
            Zero.CHRONO_BREAK, Blaster.MAGNUM_PUNCH, Blaster.DOUBLE_BLAST, Blaster.REVOLVING_BLAST, Blaster.REVOLVING_CANNON_MASTERY, Blaster.REVOLVING_CANNON_1, Blaster.REVOLVING_CANNON, Blaster.BOBBING, Blaster.WEAVING, Blaster.HAMMER_SMASH -> return true
        }

        return false
    }

    /** v271 right-click toggles sent as SKILL_ACTION_TOGGLE (client list 0x140eccae0). */
    val ACTION_TOGGLE_SKILLS: MutableSet<Int> = java.util.Set.of(
            1100013, 1210016, 2121052, 2141010, 2211011, 2241007, 2311001, 2341002, 3001007, 3011005, 3111013, 3141000,
            3141001, 3141002, 3141003, 3141004, 3301003, 4121054, 4141500, 4221018, 4341054, 4361002, 4361003, 5341014,
            11001025, 11100031, 14001026, 14121052, 14141018, 15100027, 15101021, 15140008, 15141003, 15141004, 20040217,
            20040219, 21111030, 23141007, 24141500, 31120046, 32001016, 33111002, 35101002, 35101005, 35141003, 35141004,
            35141005, 36141000, 36141500, 42001003, 42111001, 42111005, 42121003, 64121001, 64141013, 65121054, 65141500,
            151100006, 162111000, 172111008, 400001018, 400001036, 400001064, 400011001, 400011002, 400011015, 400011055,
            400011098, 400011100, 400011116, 400011118, 400011121, 400011131, 400021000, 400031003, 400041032, 400041035,
            400051008, 400051018, 400051042, 500001008, 500001068, 500001070)
    /** The id the client keys a toggle under (0x1453753f0): upgraded versions share their base's toggle. */
    val ACTION_TOGGLE_BASE: MutableMap<Int, Int> = java.util.Map.ofEntries(
            java.util.Map.entry(2121052, 2141010), java.util.Map.entry(2241007, 2211011),
            java.util.Map.entry(3141001, 3141000), java.util.Map.entry(3141003, 3141002),
            java.util.Map.entry(3141004, 3111013), java.util.Map.entry(4361002, 4341054),
            java.util.Map.entry(14141018, 14121052), java.util.Map.entry(15141004, 15141003),
            java.util.Map.entry(35141003, 35101002), java.util.Map.entry(35141005, 35141004),
            java.util.Map.entry(64141013, 64121001), java.util.Map.entry(400001064, 400001036),
            java.util.Map.entry(400011002, 400011001), java.util.Map.entry(400011100, 400011098))

    /** Toggles GMS answers with the quest-ex 1544 record alone, without SKILL_ON_OFF_EFFECT. */
    val RECORD_ONLY_ACTION_TOGGLES: MutableSet<Int> = mutableSetOf(
        Archer.DOUBLE_JUMP,
        Job.ERDA_SHOWER
    )
    /** Toggles GMS sends no SKILL_ON_OFF_EFFECT for on login or a map change while they are on. */
    val NO_ENTRY_EFFECT_ACTION_TOGGLES: MutableSet<Int> = mutableSetOf(
        Archer.DOUBLE_JUMP,
        Job.ERDA_SHOWER, Job.MANA_OVERLOAD
    )
    @JvmStatic
    fun isActionToggleSkill(skillId: Int): Boolean {
        return ACTION_TOGGLE_SKILLS.contains(skillId)
    }
    @JvmStatic
    fun isRecordOnlyActionToggle(baseSkillId: Int): Boolean {
        return RECORD_ONLY_ACTION_TOGGLES.contains(baseSkillId)
    }
    @JvmStatic
    fun sendsEntryEffect(baseSkillId: Int): Boolean {
        return !NO_ENTRY_EFFECT_ACTION_TOGGLES.contains(baseSkillId)
    }
    @JvmStatic
    fun getActionToggleBase(skillId: Int): Int {
        return ACTION_TOGGLE_BASE.getOrDefault(skillId, skillId)
    }
    @JvmStatic
    fun isNoExtraSkill(skillID: Int): Boolean {
        return skillID == Kinesis.ULTIMATE_PRESSURE || skillID == Kinesis.HEXA_ULTIMATE_PRESSURE || skillID == Blaster.HYPER_MAGNUM_PUNCH || skillID == RuneStone.LIBERATE_THE_RUNE_OF_IGNITION || skillID == Cadena.MUSCLE_MEMORY_FINALE
                || skillID == HoYoung.THREE_PATHS_APPARITION_ATTACK_1 || skillID == HoYoung.THREE_PATHS_APPARITION_ATTACK_2
                || skillID == HoYoung.THREE_PATHS_APPARITION_ATTACK_3
                || Ren.isSpiritStrike(skillID)
    }
    @JvmStatic
    fun isUserCloneSummon(skillID: Int): Boolean {
        when (skillID) {
            14111024, 14121054, 14121055, 14121056, 131001017, 131002017, 131003017, 400011005, 400031007, 400031008, 400031009, 400041095, 500061004 -> return true
        }
        return false
    }
    @JvmStatic
    fun isStateUsingSummon(skillId: Int): Boolean {
        when (skillId) {
            Illium.DEPLOY_CRYSTAL, NightWalker.SHADOW_SLIDE, NightWalker.HEXA_SHADOW_SLIDE, HoYoung.ABSORBING_VORTEX -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isDivineEchoMimicSkills(skillId: Int): Boolean {
        when (skillId) {
            Paladin.DIVINE_CHARGE, Paladin.DIVINE_MARK, Paladin.BLAST, Paladin.HEAVENS_HAMMER, Paladin.SMITE_SHIELD, Paladin.NOBLE_DEMAND, Paladin.MAGIC_CRASH_PALLY, Paladin.ELEMENTAL_FORCE, Paladin.SACROSANCTITY, Paladin.HP_RECOVERY -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isSuborbitalStrike(skillID: Int): Boolean {
        return skillID >= 400051028 && skillID <= 400051032
    }
    @JvmStatic
    fun isSummonJaguarSkill(skillID: Int): Boolean {
        return skillID >= 33001007 && skillID <= 33001015
    }
    @JvmStatic
    fun isShadowAssault(skillID: Int): Boolean {
        return skillID >= 400041002 && skillID <= 400041005
                || skillID == 500061025 || skillID == 500061026; /*HEXA Shadow Assault*/
    }
    @JvmStatic
    fun isMatching(rootId: Int, job: Int): Boolean {
        val matchingStart = job / 100 == rootId / 100
        var matching = matchingStart
        if (matchingStart && rootId % 100 != 0) {
            // job path must match
            if (rootId == 301) {
                matching = JobConstants.isPathFinder(job)
            } else {
                val path = (rootId % 100) / 10
                matching = path == (job % 100) / 10 || path == 0
            }
        }
        return matching
    }

    // Used for Skills that are leveled through a different skill
    /**
    * Skills that take no SP: their level is another skill's (String.wz "Unaffected by SP. Instead this skill is based
    * on the skill level of ..."): Sia's Empowered Ray and Enhanced Boom follow Stellar Enhancement II. Night Walker's
    * Shadow Bat attacks (Skill.wz info/invisible, listed in Shadow Bat's psdSkill) follow Shadow Bat; the skill window
    * doesn't show them.
    * @return the skill whose level it has, or 0
     */
    @JvmStatic
    fun getLevelSourceSkill(skillID: Int): Int {
        return when (skillID) {
            SiaAstelle.EMPOWERED_RAY, SiaAstelle.ENHANCED_BOOM -> SiaAstelle.STELLAR_ENHANCEMENT_II
            NightWalker.SHADOW_BAT_ATOM, NightWalker.SHADOW_BAT_FROM_MOB_ATOM -> NightWalker.SHADOW_BAT
            Noblesse.ELEMENTAL_SHIFT_HIGH -> Noblesse.ELEMENTAL_SHIFT_FLASH
            else -> 0

        }
    }
    @JvmStatic
    fun getAutoLevelSkillsBySkillID(skillID: Int): IntArray {
        when (skillID) {
            Illium.RADIANT_JAVELIN -> return intArrayOf(Illium.RADIANT_ORB)
            Illium.RADIANT_JAVELIN_II -> return intArrayOf(Illium.RADIANT_ORB_II)
            Evan.DRAGON_FLASH -> return intArrayOf(Evan.WIND_FLASH, Evan.RETURN_FLASH)
            Evan.DRAGON_DIVE -> return intArrayOf(Evan.THUNDER_CIRCLE, Evan.RETURN_DIVE)
            HoYoung.EARTH_BREAK_REAL -> return intArrayOf(HoYoung.EARTH_BREAK_FAKE)
            Kain.SCATTERING_SHOT -> return intArrayOf(Kain.SCATTERING_SHOT_POSSESS)
            Kain.STRIKE_ARROW_2_PASSIVE -> return intArrayOf(Kain.STRIKE_ARROW_2_POSSESS)
            Kain.SHAFT_BREAK -> return intArrayOf(Kain.SHAFT_BREAK_PASSIVE)
            Kain.FALLING_DUST -> return intArrayOf(Kain.FALLING_DUST_PASSIVE)
            Aran.ADRENALINE_RUSH -> return intArrayOf(Aran.ADRENALINE_RUSH_ACTIVATE)
            SiaAstelle.STELLAR_ENHANCEMENT_II -> return intArrayOf(SiaAstelle.EMPOWERED_RAY, SiaAstelle.ENHANCED_BOOM)
            NightWalker.SHADOW_BAT -> return intArrayOf(NightWalker.SHADOW_BAT_ATOM, NightWalker.SHADOW_BAT_FROM_MOB_ATOM)
            else -> return intArrayOf()
        }
    }

    // is_skill_from_item(signed int nSkillID)
    @JvmStatic
    fun isSkillFromItem(skillID: Int): Boolean {
        when (skillID) {
            80011123, 80011247, 80011248, 80011249, 80011250, 80011251, 80011261, 80012584, 80011295, 80011346, 80011347, 80011348, 80011349, 80011475, 80011476, 80011477, 80011478, 80011479, 80011480, 80011481, 80011482, 80011492, 80011513, 80011540, 80001768, 80001705, 80001941, 80010040 -> return true /*Altered Fate*/
        }
        // Tower of Oz skill rings
        return (skillID >= 80001455 && skillID <= 80001479)
    }

    /**
    * Passive Hyper Skill points a level gives, for the client's Hyper Skill window (it adds these up itself through
    * the instance table request): the same levels the server counts.
     */
    @JvmStatic
    fun getHyperPassiveSkillSpByLv(chr: Char, level: Int): Int {
        for (l in passiveHyperSpLevels(chr)) {
            if (level.toInt() == l.toInt()) {
                return 1
            }
        }
        return 0
    }
    @JvmStatic
    fun getHyperActiveSkillSpByLv(level: Int): Int {

return if (level.toInt() == ACTIVE_HYPER_SKILL_1.toInt() || level.toInt() == ACTIVE_HYPER_SKILL_2.toInt() || level.toInt() == ACTIVE_HYPER_SKILL_3.toInt()) 1 else 0
    }
    @JvmStatic
    fun isArkSkill1(skillID: Int): Boolean {
        return JobConstants.isArk((skillID / 10000))
    }
    @JvmStatic
    fun isArkSkill2(skillID: Int): Boolean {
        when (skillID) {
            155001100, 155120000 -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isArkForceAtomAttack(skillID: Int): Boolean {
        when (skillID) {
            Ark.BASIC_CHARGE_DRIVE_ATOM, Ark.SCARLET_CHARGE_DRIVE_ATOM, Ark.GUST_CHARGE_DRIVE_ATOM, Ark.ABYSSAL_CHARGE_DRIVE_ATOM, Ark.IMPENDING_DEATH_ATOM, Ark.VENGEFUL_HATE -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun getNoviceSkillRoot(job: Short): Int {
        if (job / 100 == 22 || job.toInt() == 2001) {
            return JobConstants.JobEnum.EVAN_NOOB.getJobId()
        }
        if (job / 100 == 23 || job.toInt() == 2002) {
            return JobConstants.JobEnum.MERCEDES.getJobId()
        }
        if (job / 100 == 24 || job.toInt() == 2003) {
            return JobConstants.JobEnum.PHANTOM.getJobId()
        }
        if (JobConstants.isDemon(job.toInt())) {
            return JobConstants.JobEnum.DEMON.getJobId()
        }
        if (JobConstants.isMihile(job.toInt())) {
            return JobConstants.JobEnum.NAMELESS_WARDEN.getJobId()
        }
        if (JobConstants.isLuminous(job.toInt())) {
            return JobConstants.JobEnum.LUMINOUS.getJobId()
        }
        if (JobConstants.isAngelicBuster(job.toInt())) {
            return JobConstants.JobEnum.ANGELIC_BUSTER.getJobId()
        }
        if (JobConstants.isXenon(job.toInt())) {
            return JobConstants.JobEnum.XENON.getJobId()
        }
        if (JobConstants.isShade(job.toInt())) {
            return JobConstants.JobEnum.SHADE.getJobId()
        }
        if (JobConstants.isKinesis(job.toInt())) {
            return JobConstants.JobEnum.KINESIS_0.getJobId()
        }
        if (JobConstants.isBlaster(job.toInt())) {
            return JobConstants.JobEnum.CITIZEN.getJobId()
        }
        if (JobConstants.isHayato(job.toInt())) {
            return JobConstants.JobEnum.HAYATO.getJobId()
        }
        if (JobConstants.isKanna(job.toInt())) {
            return JobConstants.JobEnum.KANNA.getJobId()
        }
        return 1000 * (job / 1000)
    }
    @JvmStatic
    fun getNoviceSkillFromRace(skillID: Int): Int {
        if (skillID == 50001215 || skillID == 10001215) {
            return 1005
        }
        if (isCommonSkill(skillID) || (skillID >= 110001500 && skillID <= 110001504)) {
            return skillID
        }
        if (isNoviceSkill(skillID)) {
            return skillID % 10000
        }
        return 0
    }
    @JvmStatic
    fun getBuffSkillItem(buffSkillID: Int): Int {
        val novice = getNoviceSkillFromRace(buffSkillID)
        when (novice) {
            86 -> return 2022746 /*Dark Angelic Blessing*/
            88 -> return 2022747 /*Angelic Blessing*/
            91 -> return 2022764 /*White Angelic Blessing*/
            180 -> return 2022823 /*Lightning God's Blessing*/
            80000086 -> return 2023189 /*White Angelic Blessing*/
            80000155 -> return 2022823 /*Lightning God's Blessing*/
            80010065 -> return 2023189 /*Goddess' Guard*/
            80011150 -> return 1112932
        }
        return 0
    }
    @JvmStatic
    fun getMakingSkillName(skillID: Int): String? {
        when (skillID) {
            92000000 -> return "Herbalism"
            92010000 -> return "Mining"
            92020000 -> return "Smithing"
            92030000 -> return "Accessory Crafting"
            92040000 -> return "Alchemy"
        }
        return null
    }
    @JvmStatic
    fun recipeCodeToMakingSkillCode(skillID: Int): Int {
        return 10000 * (skillID / 10000)
    }
    @JvmStatic
    fun getNeededProficiency(level: Int): Int {
        if (level > 0 && level < MAKING_SKILL_EXPERT_LEVEL) {
            return ((100 * level * level) + (level * 400)) / 2
        } else if (level == MAKING_SKILL_EXPERT_LEVEL) {
            return 45000
        } else if (level == MAKING_SKILL_MASTER_LEVEL) {
            return 160000
        }
        return 0
    }
    @JvmStatic
    fun isSynthesizeRecipe(recipeID: Int): Boolean {
        return isMakingSkillRecipe(recipeID) && recipeID % 10000 == 9001
    }
    @JvmStatic
    fun isDecompositionRecipeScroll(recipeID: Int): Boolean {
        return isMakingSkillRecipe(recipeID)
                && recipeCodeToMakingSkillCode(recipeID) == 92040000
                && recipeID - 92040000 >= 9003
                && recipeID - 92040000 <= 9006
    }
    @JvmStatic
    fun isDecompositionRecipeCube(recipeID: Int): Boolean {
        return isMakingSkillRecipe(recipeID) && recipeCodeToMakingSkillCode(recipeID) == 92040000 && recipeID == 92049002
    }

    /** Skill.wz Recipe_9204 92049000, the recipe the equipment extraction request uses (EquipExtraction). */
    const val EQUIP_EXTRACTION_RECIPE: Int = 92049000
    @JvmStatic
    fun isDecompositionRecipe(recipeID: Int): Boolean {
        return recipeID == EQUIP_EXTRACTION_RECIPE || isDecompositionRecipeCube(recipeID)
                || isDecompositionRecipeScroll(recipeID)
    }
    @JvmStatic
    fun getFairyBlessingByJob(job: Short): Int {
        val beginJob = JobConstants.JobEnum.getJobById(job.toInt())!!.getBeginnerJobId()
        // xxxx0012, where xxxx is the "0th" job
        return beginJob * 10000 + 12
    }
    @JvmStatic
    fun getEmpressBlessingByJob(job: Short): Int {
        val beginJob = JobConstants.JobEnum.getJobById(job.toInt())!!.getBeginnerJobId()
        // xxxx0073, where xxxx is the "0th" job
        return beginJob * 10000 + 73
    }

    /** Empress's Might: the skills (Explorer beginner ids) that keep a character from using Bypass Keys. */
    @JvmField
    val EMPRESS_MIGHT_SKILLS: IntArray = intArrayOf(
        74, 80
    )
    @JvmStatic
    fun isBlessingSkill(skillId: Int): Boolean {
        // the blessings are exactly <beginner job>0012 and <beginner job>0073, never the shared 8000xxxx/8001xxxx
        // skills; a plain "ends in 12/73" check also matches e.g. the Ignore Defense Hyper Stat (80000412), Elven
        // Grace (20020112) and Fury Unleashed (30010112)
        val root = skillId / 10000
        return root != 8000 && root != 8001 && JobConstants.isBeginnerJob(root)
                && (skillId % 10000 == 12 || skillId % 10000 == 73)
    }
    @JvmStatic
    fun isBeginnerSpAddableSkill(skillID: Int): Boolean {
        return skillID == 1000 || skillID == 1001 || skillID == 1002 || skillID == 140000291 || skillID == 30001000
                || skillID == 30001001 || skillID == 30001002
    }
    @JvmStatic
    fun isWingedJavelinOrAbyssalCast(skillID: Int): Boolean {
        when (skillID) {
            152110004, 152120016, 155121003 -> return true
        }
        return false
    }
    @JvmStatic
    fun isRandomAttackSkill(skillID: Int): Boolean {
        when (skillID) {
            80001762, 80002208, 80002459, 80011549 -> return true /*No Name*/
        }
        return false
    }
    @JvmStatic
    fun isSentientArrowOrTornadoFlight(skillID: Int): Boolean {
        return skillID == 13111020 || skillID == 112111016
    }
    @JvmStatic
    fun isSomeAA(skillID: Int): Boolean {
        // the client's 0x141023790 (melee writer 0x145644f30: int, 2 shorts, byte); v271 drops the Kinesis tornado /
        // Mind Over Matter and Baby Bombers ids and adds the Wild Arrow Blast hits
        when (skillID) {
            3221024, 3241008, 3241009, 3301004, 3311011, 3311013, 3321005, 3321039, 3341001, 3341014, 4101014, 5211021, 5241014, 33101001, 33111007, 33121003, 33141002, 64111012, 64141029, 80003387, 400021029, 400031035 -> return true
        }
        return false
    }
    @JvmStatic
    fun isLuckOfTheDrawSkill(skillID: Int): Boolean {
        val num = skillID - 400041011
        return num >= 0 && num <= 4
    }
    @JvmStatic
    fun isSomeBlasterSkill(skillID: Int): Boolean {
        when (skillID) {
            Blaster.WEAVING_ATTACK, Blaster.WEAVING, Blaster.HAMMER_SMASH, Blaster.BOBBING, Blaster.BOBBING_ATTACK, Blaster.REVOLVING_CANNON_RELOAD, Blaster.REVOLVING_CANNON -> return true
        }
        return false
    }
    @JvmStatic
    fun isSummon(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null || skillId == Magician.GUIDED_ARROW) {
            return false
        }
        return si.isSummon()
    }
    @JvmStatic
    fun isShootObj(skillId: Int): Boolean {

        when (skillId) {
            Bishop.PEACEMAKER_EXPLOSION, HoYoung.MASTER_CLONE_TRANSFORMATION_MOB_DEBUFF -> return true
        }

        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return false
        }
        return si.isShootObject()
    }
    @JvmStatic
    fun isAffectedArea(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return false
        }
        return si.isAffectedArea()
    }
    @JvmStatic
    fun isSelfDestructSummon(skillId: Int): Boolean {
        when (skillId) {
            Mechanic.ROBO_LAUNCHER_RM7, Mechanic.ROCK_N_SHOCK, Mechanic.SUPPORT_UNIT_HEX, Mechanic.ENHANCED_SUPPORT_UNIT, Mechanic.BOTS_N_TOTS, Mechanic.BOTS_N_TOTS_SUB_SUMMON, Mechanic.HEXA_BOTS_N_TOTS, Mechanic.HEXA_BOTS_N_TOTS_SUB_SUMMON -> return true
        }
        return false
    }
    @JvmStatic
    fun isExplodeOnDeathSummon(skillId: Int): Boolean {
        when (skillId) {
            Cadena.APOCALYPSE_CANNON_SUMMON, DawnWarrior.RIFT_OF_DAMNATION_SUMMON, NightLord.DARK_LORDS_OMEN, DemonSlayer.SPIRIT_OF_RAGE, Jett.GRAVITY_CRUSH, AngelicBuster.SPARKLE_BURST, BeastTamer.CUB_CAVALRY_SUMMON_1, BeastTamer.CUB_CAVALRY_SUMMON_2, BeastTamer.CUB_CAVALRY_SUMMON_3, BeastTamer.CUB_CAVALRY_SUMMON_4 -> return true
        }
        return false
    }
    @JvmStatic
    fun isSpecialEffectSkill(skillID: Int): Boolean {
        return isExplosionSkill(skillID) || skillID == BattleMage.DARK_SHOCK || skillID == 80002206 ||
                skillID == 80000257 || skillID == 80000260 || skillID == 80002599
    }
    @JvmStatic
    fun isExplosionSkill(skillID: Int): Boolean {
        return skillID == Xenon.TRIANGULATION
                || skillID == 36141008 /*HEXA Triangulation*/
                || skillID == AngelicBuster.LOVELY_STING_EXPLOSION
                || skillID == DawnWarrior.IMPALING_RAYS_EXPLOSION
                || skillID == BlazeWizard.IGNITION_EXPLOSION
    }
    @JvmStatic
    fun isCardinalForceSkill(skillID: Int): Boolean {
        return isDelugeSkill(skillID) || isBurstAttackingSkill(skillID) || isTorrentSkill(skillID)
    }
    @JvmStatic
    fun isAncientForceSkill(skillID: Int): Boolean {
        when (skillID) {
            Pathfinder.SWARM_SHOT, Pathfinder.TRIPLE_IMPACT, Pathfinder.GLYPH_OF_IMPALEMENT, Pathfinder.NOVA_BLAST, Pathfinder.ANCIENT_TEMPEST -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isEnchantForceSkill(skillID: Int): Boolean {
        when (skillID) {
            Pathfinder.COMBO_ASSAULT_NONE, Pathfinder.COMBO_ASSAULT_DELUGE, Pathfinder.COMBO_ASSAULT_BURST, Pathfinder.COMBO_ASSAULT_TORRENT, Pathfinder.ANCIENT_ASTRA_NONE, Pathfinder.ANCIENT_ASTRA_DELUGE, Pathfinder.ANCIENT_ASTRA_BURST_HOLD, Pathfinder.ANCIENT_ASTRA_BURST, Pathfinder.ANCIENT_ASTRA_TORRENT, Pathfinder.OBSIDIAN_BARRIER_NONE, Pathfinder.OBSIDIAN_BARRIER_TORRENT, Pathfinder.OBSIDIAN_BARRIER_BURST, Pathfinder.OBSIDIAN_BARRIER_DELUGE -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isDelugeSkill(skillID: Int): Boolean {
        when (skillID) {
            Pathfinder.CARDINAL_DELUGE, Pathfinder.CARDINAL_DELUGE_AMPLIFICATION, Pathfinder.CARDINAL_DELUGE_ADVANCED, Pathfinder.HEXA_CARDINAL_DELUGE -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isBurstAttackingSkill(skillID: Int): Boolean {
        when (skillID) {
            Pathfinder.CARDINAL_BURST, Pathfinder.CARDINAL_BURST_AMPLIFICATION, Pathfinder.CARDINAL_BURST_ADVANCED, 3341001 -> return true /*HEXA Cardinal Burst*/
            else -> return false
        }
    }
    @JvmStatic
    fun isTorrentSkill(skillID: Int): Boolean {
        when (skillID) {
            Pathfinder.CARDINAL_TORRENT, Pathfinder.CARDINAL_TORRENT_SWEEP, Pathfinder.CARDINAL_TORRENT_ADVANCED, Pathfinder.CARDINAL_TORRENT_SWEEP_ADVANCED, 3341008 -> return true /*HEXA Cardinal Torrent*/
            else -> return false
        }
    }
    @JvmStatic
    fun isBurstSkill(skillID: Int): Boolean {
        return skillID == 3301004 || skillID == 3311013 || skillID == 3321005 || skillID == 3341001
    }
    @JvmStatic
    fun getCorrectMpConSkillID(skillID: Int): Int {
        when (skillID) {
            Hero.SWORD_ILLUSION_2, Hero.SWORD_ILLUSION_3 -> return Hero.SWORD_ILLUSION
            else -> return skillID
        }
    }
    @JvmStatic
    fun getCorrectCooltimeSkillID(skillID: Int): Int {
        if (SkillConstants.isChampCharge(skillID)) {
            return BeastTamer.CHAMP_CHARGE
        }
        if (isHexaConversionOverdrive(skillID)) {
            return Job.CONVERSION_OVERDRIVE
        }
        if (isHexaBranchSkill(skillID)) {
            return getHexaBranchBaseSkill(skillID)
        }
        val boostedBase = getHexaBoostBaseSkill(skillID)
        if (boostedBase != skillID) {
            return boostedBase
        }
        if (skillID == Lethe.FORWARD) {
            return Lethe.HALT
        }

        when (skillID) {
            Job.ERDA_FOUNTAIN -> return Job.ERDA_SHOWER
            Job.BLINK_FLOAT -> return Job.BLINK
            Job.HEXA_TWILIGHT_BLOOM, Job.HEXA_TWILIGHT_BLOOM_2 -> return Job.SENGOKU_FORCE_ASSEMBLE
            SiaAstelle.SHINE_TREE_OF_STARS_A, SiaAstelle.SHINE_TREE_OF_STARS_B -> return SiaAstelle.TREE_OF_STARS /*(Sol Janus: Dawn's 500001002, 500001003 and 500001004 each have their own 60 s cooldown: the client casts; the next one while the first waits, up to three spirits. Sharing one cooldown refused the 2nd and 3rd.); Sia Astelle: a fused Stellar shares its base skill's cooldown*/
            182001002, 182101002, 182111002, 182121042, 182121044, 400021148, 182141002, 182111004, 182111006 -> return skillID - 1 /*Fomalhaut; the SHINE versions replace the base skill on the quickslot (changeSkill), so the client keeps them on; the base skill's cooldown, fused or not (Stellar II - Algol 45 s, Stellar V - Fomalhaut 30 s)*/
            182141004, 182141005 -> return SiaAstelle.STELLAR_ALGOL /*SHINE Algol, fusion*/
            182141008, 182141009 -> return SiaAstelle.STELLAR_FOMALHAUT /*SHINE Fomalhaut, fusion*/
            SiaAstelle.HEXA_SHINE -> return SiaAstelle.SHINE /*the boosted Shine pays Shine's cooldown, as the client keys it*/
            182121005, 182121009 -> return skillID - 2 /*Sadalmelik*/
            400021145 -> return 400021143 /*Sirius; Ren: the learned Burrowing Earth has no cooltime; the hidden one holds it (see getCooltimeLevelSkillID)*/
            Ren.BURROWING_EARTH, Ren.HEXA_BURROWING_EARTH -> return Ren.BURROWING_EARTH_EFF
            DawnWarrior.BLAZING_ASSAULT -> return DawnWarrior.LUSTER_CHARGE /*Night Walker: the weakened Dark Omen (cast while Shadow Bat is on) has no cooltime of its own*/
            NightWalker.DARK_OMEN_WEAKENED -> return NightWalker.DARK_OMEN
            NightWalker.HEXA_DARK_OMEN_WEAKENED -> return NightWalker.HEXA_DARK_OMEN /*the v271 cast ids have no cooltime either; the client keys them to the same cooldown*/
            NightWalker.DARK_OMEN_V271 -> return NightWalker.DARK_OMEN
            NightWalker.HEXA_DARK_OMEN_V271 -> return NightWalker.HEXA_DARK_OMEN /*Erel Light: the enhanced and SHINE Fury / Sting of Roan share the base skill's cooldown*/
            ErelLight.ENHANCED_FURY_OF_ROAN_I, ErelLight.SHINE_FURY_OF_ROAN_ONE, ErelLight.SHINE_FURY_OF_ROAN_TWO -> return ErelLight.FURY_OF_ROAN
            ErelLight.SHINE_STING_OF_ROAN_ONE, ErelLight.SHINE_STING_OF_ROAN_TWO -> return ErelLight.STING_OF_ROAN /*Hero*/
            Hero.SWORD_ILLUSION_2, Hero.SWORD_ILLUSION_3 -> return Hero.SWORD_ILLUSION
            Pathfinder.ANCIENT_ASTRA_DELUGE, Pathfinder.ANCIENT_ASTRA_BURST_HOLD, Pathfinder.ANCIENT_ASTRA_BURST, Pathfinder.ANCIENT_ASTRA_TORRENT -> return Pathfinder.ANCIENT_ASTRA_NONE
            Luminous.AETHER_CONDUIT_EQ, Luminous.AETHER_CONDUIT_D -> return Luminous.AETHER_CONDUIT_L
            Luminous.TWILIGHT_NOVA_D, Luminous.TWILIGHT_NOVA_EQ -> return Luminous.TWILIGHT_NOVA_L
            Luminous.HEXA_TWILIGHT_NOVA_D, Luminous.HEXA_TWILIGHT_NOVA_EQ -> return Luminous.HEXA_TWILIGHT_NOVA_L /*Sword of Light attacks come in as its unlearned variants*/
            Mihile.SWORD_OF_LIGHT_3, Mihile.SWORD_OF_LIGHT_4, Mihile.SWORD_OF_LIGHT_5 -> return Mihile.SWORD_OF_LIGHT
            Cadena.SUMMON_SCIMITAR_AIR -> return Cadena.SUMMON_SCIMITAR
            Corsair.NAUTILUS_ASSAULT_2, Corsair.NAUTILUS_ASSAULT_3 -> return Corsair.NAUTILUS_ASSAULT /*Zero: a HEXA stage skill shares the cooldown of the stage skill it replaces*/
            Zero.HEXA_GIGA_CRASH -> return Zero.GIGA_CRASH
            Zero.HEXA_WIND_CUTTER -> return Zero.WIND_CUTTER
            Zero.HEXA_SPIN_DRIVER_STAGE -> return Zero.SPIN_DRIVER_STAGE
            Zero.HEXA_ROLLING_CROSS -> return Zero.ROLLING_CROSS
            Zero.HEXA_FLASH_CUT -> return Zero.FLASH_CUT
            Zero.HEXA_FLASH_ASSAULT -> return Zero.FLASH_ASSAULT /*Kanna: a HEXA enhancement shares the cooldown of the skill it replaces*/
            Kanna.HEXA_SUMMON_ONI -> return Kanna.SUMMON_ONI
            Kanna.HEXA_SUMMON_TENGU -> return Kanna.SUMMON_TENGU
            Kanna.HEXA_SUMMON_OROCHI -> return Kanna.SUMMON_OROCHI
            Kanna.HEXA_ORDER_SPINNING_STRIKE -> return Kanna.ORDER_SPINNING_STRIKE
            Kanna.HEXA_ORDER_SHADE_FLETCHED_ARROW -> return Kanna.ORDER_SHADE_FLETCHED_ARROW /*Skill.wz 42141010 info/CooltimeCheckSkillID_WZ2*/
            Kanna.HEXA_ORDER_PULVERIZING_STRIKE -> return Kanna.ORDER_PULVERIZING_STRIKE /*Skill.wz 42141023 info/CooltimeCheckSkillID_WZ2*/
            Kanna.HEXA_ORDER_EXECUTE -> return Kanna.ORDER_EXECUTE /*Skill.wz 42141001 info/CooltimeCheckSkillID_WZ2*/
            Kanna.HEXA_HEART_WRECK_TALISMAN -> return Kanna.HEART_WRECK_TALISMAN
            BeastTamer.AERIAL_RELIEF + 1, BeastTamer.AERIAL_RELIEF + 2, BeastTamer.AERIAL_RELIEF + 3 -> return BeastTamer.AERIAL_RELIEF /*V skill  Blessing*/
            Job.GRANDIS_BLESSING_NOVA, Job.GRANDIS_BLESSING_FLORA -> return Ark.GRANDIS_BLESSING /*Ark*/
            Ark.TENACIOUS_INSTINCT, Ark.TENACIOUS_INSTINCT_COMBO, Ark.UNSTOPPABLE_IMPULSE_COMBO -> return Ark.UNSTOPPABLE_IMPULSE
            Ark.SCARLET_CHARGE_DRIVE_AIR, Ark.SCARLET_CHARGE_DRIVE_ATTACK_COMBO_1 -> return Ark.SCARLET_CHARGE_DRIVE_ATTACK_1
            Ark.GRIEVOUS_WOUND_AIR, Ark.GRIEVOUS_WOUND_COMBO -> return Ark.GRIEVOUS_WOUND
            Ark.GUST_CHARGE_DRIVE_ATTACK_COMBO -> return Ark.GUST_CHARGE_DRIVE_ATTACK
            Ark.INSATIABLE_HUNGER_FINISHER, Ark.INSATIABLE_HUNGER_COMBO -> return Ark.INSATIABLE_HUNGER
            Ark.UNBRIDLED_CHAOS_COMBO -> return Ark.UNBRIDLED_CHAOS
            Mercedes.SPIRIT_NIMBLE_FLIGHT_V -> return Mercedes.SPIRIT_NIMBLE_FLIGHT_H /*Resistance*/
            Ark.RESISTANCE_INFANTRY_2 -> return Ark.RESISTANCE_INFANTRY_1 /*Kaiser*/
            Kaiser.INFERNO_BREATH_FINAL_FORM -> return Kaiser.INFERNO_BREATH
            Kaiser.TEMPEST_BLADES_FIVE_FF -> return Kaiser.TEMPEST_BLADES_FIVE
            Kaiser.TEMPEST_BLADES_THREE_FF -> return Kaiser.TEMPEST_BLADES_THREE
            Kaiser.DRACO_SURGE_ATTACK_FF -> return Kaiser.DRACO_SURGE_ATTACK
            Kaiser.DRAGON_BARRAGE_FINAL_FORM -> return Kaiser.DRAGON_BARRAGE /*Beast Tamer*/
            BeastTamer.ADV_THUNDER_DASH -> return BeastTamer.THUNDER_DASH
            BeastTamer.MEOW_CARD_GOLD_SKILL -> return BeastTamer.MEOW_CARD /*Dual Blade*/
            BladeMaster.HAUNTED_EDGE_ASURA, BladeMaster.HAUNTED_EDGE_YAKSA -> return BladeMaster.HAUNTED_EDGE /*Phantom*/
            Phantom.RIFT_BREAK_ALL_ATTACKS_IN_ONE -> return Phantom.RIFT_BREAK_TELEPORT /*Pathfinder*/
            Pathfinder.RELIC_UNBOUND_DELUGE_1, Pathfinder.RELIC_UNBOUND_BURST_1, Pathfinder.RELIC_UNBOUND_TORRENT -> return Pathfinder.RELIC_UNBOUND /*Adele*/
            Adele.RUIN + 1 -> return Adele.RUIN /*Kain*/
            Kain.SHADOW_STEP_VERTICAL_DOWN, Kain.SHADOW_STEP_VERTICAL_UP -> return Kain.SHADOW_STEP_HORIZONTAL
            Jett.ALLIED_FURY + 1, Jett.ALLIED_FURY + 2, Jett.ALLIED_FURY + 3 -> return Jett.ALLIED_FURY
            Shadower.TRICKBLADE_FINISHER, Shadower.TRICKBLADE_MOB_ATTACK -> return Shadower.TRICKBLADE
            Lara.WINDING_MOUNTAIN_RIDGE_2 -> return Lara.WINDING_MOUNTAIN_RIDGE_1 /*HEXA skills share the cooldown of the skill they replace*/
            3141015 -> return 3121052 /*HEXA Gritty Gust; Gritty Gust*/
            3241013 -> return 3211018 /*HEXA Bolt Burst; Bolt Burst*/
            3241015 -> return 3221052 /*HEXA High Speed Shot; High Speed Shot*/
            2341009 -> return 2321008 /*HEXA Genesis; Genesis*/
            2241003 -> return 2221007 /*HEXA Blizzard; Blizzard*/
            2241010, IceLightning.HEXA_LIGHTNING_ORB -> return IceLightning.LIGHTNING_ORB
            IceLightning.HEXA_FROZEN_ORB -> return IceLightning.FROZEN_ORB
            5140004 -> return 5100017 /*HEXA Sea Serpent; Sea Serpent*/
            5141009 -> return 5121013 /*HEXA Nautilus Strike; Nautilus Strike*/
            5341006 -> return 5321001 /*HEXA Nautilus Strike; Nautilus Strike*/
            500061029 -> return 400051074 /*Poolmaker; Poolmaker*/
            5241002 -> return 5221022 /*HEXA Broadside; Broadside*/
            5241018 -> return 5221013 /*HEXA Nautilus Strike; Nautilus Strike*/
            5241017 -> return 5221052 /*HEXA Ugly Bomb; Ugly Bomb*/
            5241010, Corsair.ALL_ABOARD_MURAT -> return Corsair.SCURVY_SUMMONS_MURAT
            4361005 -> return 4341011 /*HEXA Sudden Raid; Sudden Raid*/
            4361001 -> return 4341052 /*HEXA Asura's Anger; Asura's Anger*/
            4141007 -> return 4111007 /*HEXA Dark Flare; Dark Flare*/
            4141008 -> return 4121016 /*HEXA Sudden Raid; Sudden Raid*/
            4141009 -> return 4121052 /*HEXA Death Star; Death Star*/
            4241012 -> return 4211007 /*HEXA Dark Flare; Dark Flare*/
            500061025 -> return 400041002 /*Shadow Assault; Shadow Assault*/
            4241013 -> return 4221052 /*HEXA Shadow Veil; Shadow Veil*/
            4241015 -> return 4221010 /*HEXA Sudden Raid; Sudden Raid*/
            1341003 -> return 1321052 /*HEXA Nightshade Explosion; Nightshade Explosion*/
            1341009 -> return 1301014 /*HEXA Evil Eye Shock; Evil Eye Shock*/
            1141002 -> return 1121052 /*HEXA Rising Rage; Rising Rage*/
            1141006 -> return 1121054 /*HEXA Cry Valhalla; Cry Valhalla*/
            1241004 -> return 1221019 /*HEXA Divine Mark; Divine Mark*/
            1241007 -> return 1221011 /*HEXA Heaven's Hammer; Heaven's Hammer*/
            12141007 -> return 12121001 /*HEXA Blazing Extinction; Blazing Extinction*/
            12141010 -> return 12121054 /*HEXA Phoenix Drive; Phoenix Drive*/
            12141017 -> return 12121002 /*HEXA Towering Inferno; Towering Inferno*/
            12141018 -> return 12120023 /*HEXA Towering Inferno; Towering Inferno*/
            11141004 -> return 11121018 /*HEXA Cosmic Burst; Cosmic Burst*/
            11141005 -> return 11121014 /*HEXA Equinox Slash; Equinox Slash*/
            13141003 -> return 13121017 /*HEXA Storm Bringer; Storm Bringer*/
            13141005 -> return 13121052 /*HEXA Monsoon; Monsoon*/
            13141006 -> return 13121055 /*HEXA Storm Whim; Storm Whim*/
            151140003 -> return 151100013 /*HEXA Aetherial Arms (v271 ids); Aetherial Arms*/
            151141016 -> return 151121003 /*HEXA Aether Bloom; Aether Bloom*/
            151141015 -> return 151111001 /*HEXA Reign of Destruction; Reign of Destruction*/
            151141017 -> return 151121041 /*HEXA Shardbreaker; Shardbreaker*/
            36141012 -> return 36121052 /*HEXA Orbital Cataclysm; Orbital Cataclysm*/
            24141006 -> return 24121052 /*HEXA Carte Rose Finale; Carte Rose Finale*/
            24141000 -> return 24121005 /*HEXA Tempest; Tempest*/
            Hayato.HEXA_AFTERIMAGE_SLASH -> return Hayato.AFTERIMAGE_SLASH
            Hayato.HEXA_CRESCENT_MOON_CUT -> return Hayato.CRESCENT_MOON_CUT
            Hayato.HEXA_SILENT_ARC -> return Hayato.SILENT_ARC
            Hayato.HEXA_DARK_MOON_CUT, Hayato.HEXA_DARK_MOON_CUT_2 -> return Hayato.DARK_MOON_CUT
            Hayato.HEXA_FULL_MOONS_RAGE, Hayato.HEXA_FULL_MOONS_RAGE_2 -> return Hayato.FULL_MOONS_RAGE
            else -> return skillID
        }
    }
    private fun isChampCharge(skillID: Int): Boolean {
        return skillID == BeastTamer.CHAMP_CHARGE_1
                || skillID == BeastTamer.CHAMP_CHARGE_2
                || skillID == BeastTamer.CHAMP_CHARGE_3
                || skillID == BeastTamer.CHAMP_CHARGE_4
                || skillID == BeastTamer.CHAMP_CHARGE_5
                || skillID == BeastTamer.CHAMP_CHARGE_6
                || skillID == BeastTamer.CHAMP_CHARGE_7
                || skillID == BeastTamer.CHAMP_CHARGE_8
                || skillID == BeastTamer.CHAMP_CHARGE_9
                || skillID == BeastTamer.CHAMP_CHARGE_10
                || skillID == BeastTamer.CHAMP_CHARGE_11
                || skillID == BeastTamer.CHAMP_CHARGE_12
                || skillID == BeastTamer.CHAMP_CHARGE_13
                || skillID == BeastTamer.CHAMP_CHARGE_14
    }
    @JvmStatic
    fun isAntiRepeatBuff(skillID: Int): Boolean {
        when (skillID) {
            1000003, 1121000, 1121016, 1121053, 1121054, 1211010, 1211013, 1221000, 1221014, 1221052, 1221053, 1301006, 1301007, 1311015, 1321000, 1321014, 1321015, 1321053, 2101001, 2101010, 2121000, 2121053, 2121054, 2201001, 2221000, 2221053, 2301004, 2311001, 2311003, 2321000, 2321005, 2321053, 3121000, 3121002, 3121053, 3211012, 3221000, 3221053, 3321022, 3321023, 3321041, 4001003, 4001005, 4101011, 4121000, 4121053, 4221000, 4221053, 4301003, 4341000, 4341053, 5111007, 5120012, 5121000, 5121009, 5121015, 5121053, 5121054, 5211007, 5220014, 5221000, 5221018, 5221053, 5221054, 5301003, 5311004, 5311005, 5320007, 5320008, 5321005, 5321053, 5701013, 5711024, 5721000, 5721053, 5721054, 11001022, 11001024, 11001025, 11111023, 11121000, 11101031, 11121053, 11121054, 12101000, 12101001, 12121000, 12121053, 13001022, 13101024, 13121000, 13121005, 13121053, 14001007, 14001023, 14001027, 14121000, 14121053, 15001022, 15121000, 15121005, 15121053, 20031209, 20031210, 21111012, 21121000, 21121053, 21121054, 22171068, 22171073, 22171082, 23121004, 23121005, 23121053, 23121054, 24121004, 24121007, 24121008, 24121053, 25101009, 25121108, 25121132, 27111006, 27121006, 27121009, 27121053, 27121054, 31011001, 31121003, 31121004, 31121005, 31121053, 31211003, 31211004, 31221001, 31221008, 31221053, 31221054, 32121007, 32121053, 33121007, 33121053, 35111013, 35120014, 35121053, 36111004, 36121008, 36121053, 36121054, 37121053, 41101003, 41121005, 41121053, 41121054, 42121006, 42121053, 42121054, 51101004, 51111004, 51111005, 51121005, 51121053, 51121054, 61101002, 61110211, 61110212, 61111008, 61120007, 61121014, 61121217, 64121004, 64121011, 64121054, 65111100, 65121004, 65121009, 65121011, 65121053, 65121054, 80000365, 80001816, 80011032, 100001268, 100001271, 110001511, 112121006, 112121010, 112121056, 131001018, 142121016, 400001020, 400011010, 400011066, 400011102, 400021024, 400021035, 400031002, 400041008, 400051001, 400051015, 400051033 -> return true /*Overdrive*/
            else -> return false
        }
    }

    // 272 0x1411d3120: skills whose USER_SKILL_USE_REQUEST carries a position (sender 0x144531140)
    @JvmStatic
    fun someUpgradeSkillCheck(skillID: Int): Boolean {
        when (skillID) {
            3011004, 3300002, 3301003, 3310001, 3321003, 3321004, Pathfinder.HEXA_CARDINAL_BURST_CAST, Pathfinder.HEXA_CARDINAL_DELUGE, 152001001, 152120001, 400031054 -> return true /*Mirage Silhoutte*/
            else -> return false
        }
    }
    @JvmStatic
    fun isNoProjectileConsumptionSkill(skillID: Int): Boolean {
        when (skillID) {
            4111009, 14111007, 5201008 -> return true /*Infinity Blast*/
            else -> return false
        }
    }
    @JvmStatic
    fun isMassSpellSkill(skillID: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillID)
        if (si == null) {
            return false
        }

        when (skillID) {
            SoulSkillHandler.A_QUEENLY_FRAGRANCE -> return true
        }

        when (skillID) {
            Paladin.DIVINE_ECHO, FirePoison.INFERNO_AURA, Kanna.CIRCLE_OF_SUPRESSION, Bishop.BENEDICTION, Kaiser.TEMPEST_BLADES_THREE, Kaiser.TEMPEST_BLADES_FIVE, Kaiser.TEMPEST_BLADES_THREE_FF, Kaiser.TEMPEST_BLADES_FIVE_FF, BeastTamer.MEOW_CARD, BeastTamer.MEOW_CARD_GOLD_SKILL, Mechanic.HUMANOID_MECH, Mechanic.TANK_MECH, BattleMage.WEAKENING_AURA, BattleMage.AURA_SCYTHE -> return false
        }
        return si.isMassSpell() || (si.getInfoType() == 10 && si.getFirstRect() != null)
    }
    @JvmStatic
    fun putMissingBaseStatsBySkill(stats: MutableMap<BaseStat, Int>, si: SkillInfo, slv: Int) {
        val skillId = si.getSkillId()
        val basicStatUpR = si.getValue(SkillStat.basicStatUp, slv)
        if (basicStatUpR > 0) {
            // all stats +%, as Maple Warrior's buff stat counts it (strR..lukR)
            stats.merge(BaseStat.strR, basicStatUpR, Integer::sum)
            stats.merge(BaseStat.dexR, basicStatUpR, Integer::sum)
            stats.merge(BaseStat.intR, basicStatUpR, Integer::sum)
            stats.merge(BaseStat.lukR, basicStatUpR, Integer::sum)
        }
        // pad/mad not in wz
        if (SkillConstants.isBlessingSkill(skillId)) {
            stats.put(BaseStat.pad, si.getValue(SkillStat.x, slv))
            // the skill says "Attack Power: +x, Magic ATT: +y"
            val blessingY = si.getValue(SkillStat.y, slv)
            stats.put(BaseStat.mad,(if (blessingY > 0) blessingY else si.getValue(SkillStat.x, slv))); }
        when (skillId) {
            12120009, 12100027, 22110018, 22170071, 27120007, 32120016, 32100006 -> stats.put(BaseStat.mad, si.getValue(SkillStat.x, slv)) /*Staff Mastery*/
            13120006, 3120005, 3220004, 33120000, 14120005, 4120012, 4220012, 4340013, 11120007, 15120006, 21120001, 23120009, 3320010 -> stats.put(BaseStat.pad, si.getValue(SkillStat.x, slv)) /*Ancient Bow Expertise*/
            3000001, 14100001, 14100024, 4100001, 22140018 -> stats.put(BaseStat.cr, si.getValue(SkillStat.prop, slv)) /*Critical Magic*/
            14110027, 4110014 -> stats.put(BaseStat.recoveryUp, si.getValue(SkillStat.x, slv))
            13110025, Kanna.BLESSING_OF_THE_FIVE_ELEMENTS -> stats.put(BaseStat.dmgReduce, si.getValue(SkillStat.x, slv)) /*Blessing of the Five Elements*/
            21120004 -> stats.put(BaseStat.dmgReduce, si.getValue(SkillStat.t, slv)) /*High Defense*/
            Paladin.ACHILLES -> stats.put(BaseStat.dmgReduce, si.getValue(SkillStat.y, slv))
            80000066, 80000067, 80000068, 80000069, 80000070 -> {
        // Cygnus Blessing (Pirate)
                stats.put(BaseStat.asr, si.getValue(SkillStat.x, slv))
                stats.put(BaseStat.ter, si.getValue(SkillStat.y, slv))
            }
            FirePoison.ELEMENTAL_ADAPTATION_FP, IceLightning.ELEMENTAL_ADAPTATION_IL, Bishop.DIVINE_PROTECTION -> stats.put(BaseStat.ter, si.getValue(SkillStat.asrR, slv))
            61000003, 112000010 -> stats.put(BaseStat.stance, si.getValue(SkillStat.prop, slv)) /*Dumb Luck*/
            112000012 -> stats.put(BaseStat.booster, si.getValue(SkillStat.q, slv)) /*Defense Ignorance*/
            Pathfinder.ILLUSION_STEP_ABOW -> stats.put(BaseStat.evaR, si.getValue(SkillStat.x, slv)) /*Illusion Step*/
            Pathfinder.ANCIENT_CURSE -> { /*fall through*/
                stats.clear()
                when (si.getCurrentLevel()) {
            1 -> stats.put(BaseStat.cr, -20)
            2 -> stats.put(BaseStat.pddR, -20)
            3 -> stats.put(BaseStat.asr, -20)
        }
            }
            Noblesse.ELEMENTAL_EXPERT, 50000250 -> stats.put(BaseStat.madR, si.getValue(SkillStat.padR, slv)) /*Elemental Expert*/
            DawnWarrior.WILL_OF_STEEL -> stats.put(BaseStat.dmgReduce, si.getValue(SkillStat.x, slv))
            12000024, 27000003 -> stats.put(BaseStat.magicGuard, si.getValue(SkillStat.x, slv)) /*Standard Magic Guard*/
            12110025 -> { /*Liberated magic*/
                stats.put(BaseStat.fd, si.getValue(SkillStat.z, slv))
                stats.put(BaseStat.costmpR, si.getValue(SkillStat.x, slv))
            }
            WindArcher.SECOND_WIND -> stats.remove(BaseStat.pad) /*part of the buff*/
            WindArcher.TOUCH_OF_THE_WIND, Mercedes.IGNIS_ROAR -> stats.put(BaseStat.evaR, si.getValue(SkillStat.prop, slv))
            Evan.PARTNERS -> stats.remove(BaseStat.damR) /*part of the buff*/
            DarkKnight.DARK_RESONANCE -> stats.remove(BaseStat.bd) /*part of the buff*/
            BeastTamer.HAWK_FLOCK -> { /*part of the buff; part of the buff*/
                stats.remove(BaseStat.speed)
                stats.remove(BaseStat.jump)
            }
            15110009, 5110011 -> stats.put(BaseStat.addCrOnBoss, si.getValue(SkillStat.prop, slv)) /*Precision Strikes*/
            AngelicBuster.TRUE_HEART_INHERITANCE -> stats.put(BaseStat.mastery, 10) /*gj nexon, please hardcode more.*/
            5210012 -> { /*Outlaw's Code*/
                stats.put(BaseStat.mhp, si.getValue(SkillStat.x, slv))
                stats.put(BaseStat.mmp, si.getValue(SkillStat.x, slv))
            }
            Corsair.PIRATE_REVENGE_SAIR, Buccaneer.STIMULATING_CONVERSATION -> stats.remove(BaseStat.damR) /*part of the buff*/
            Buccaneer.CROSSBONES -> stats.remove(BaseStat.padR)
            Mihile.RALLY -> {
                stats.clear()
                stats.put(BaseStat.pad, si.getValue(SkillStat.padX, slv))
            }
            Jett.BOUNTY_CHASER -> { /*part of the buff; part of the buff*/
                stats.remove(BaseStat.cr)
                stats.remove(BaseStat.damR)
            }
            Jett.HIGH_GRAVITY -> { /*part of the buff; part of the buff; part of the buff*/
                stats.remove(BaseStat.allStat)
                stats.remove(BaseStat.cr)
                stats.remove(BaseStat.stance)
            }
            BattleMage.HASTY_AURA -> {
                stats.clear()
                stats.put(BaseStat.booster, si.getValue(SkillStat.actionSpeed, slv))
                stats.put(BaseStat.speed, si.getValue(SkillStat.psdSpeed, slv))
                stats.put(BaseStat.jump, si.getValue(SkillStat.psdJump, slv))
                stats.put(BaseStat.evaR, si.getValue(SkillStat.er, slv))
            }
            BattleMage.BLUE_AURA -> {
                stats.clear()
                stats.put(BaseStat.asr, si.getValue(SkillStat.asrR, slv))
                stats.put(BaseStat.ter, si.getValue(SkillStat.terR, slv))
                stats.put(BaseStat.pddR, si.getValue(SkillStat.pddR, slv))
                stats.put(BaseStat.dmgReduce, si.getValue(SkillStat.ignoreMobDamR, slv))
            }
            BattleMage.DARK_AURA -> stats.remove(BaseStat.damR) /*part of the buff*/
            Mechanic.SUPPORT_UNIT_HEX -> stats.remove(BaseStat.hpRecovery)
            FirePoison.BURNING_MAGIC -> stats.put(BaseStat.dotBuffTimeR, si.getValue(SkillStat.x, slv))
            Illium.LUCENT_BRAND, 152110011 -> stats.put(BaseStat.mhpR, si.getValue(SkillStat.mmpR, slv)) /*Might of the Flora*/
            80011558 -> stats.put(BaseStat.mhp, si.getValue(SkillStat.mhpX, slv)) /*Konyanyachiwa*/
            20000297 -> stats.put(BaseStat.comboKillOrbExpR, si.getValue(SkillStat.x, slv)) /*Combo Kill Blessing*/
            BladeMaster.SHADOW_MELD -> stats.remove(BaseStat.pad)
            Hayato.MOONLIT_BLADE_LEARNINGS, Hayato.MOONLIT_BLADE_LEARNINGS_LINK -> stats.remove(BaseStat.crDmg)
            80011545, 80011570 -> {
        // MapleStory X Cardcaptor Sakura
                stats.remove(BaseStat.inte)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.intX, slv))
                stats.put(BaseStat.mmp, si.getValue(SkillStat.mhpX, slv))
            }
            80010108, 80002525, 80002526, 80002527, 80000109, 20010194, 33120013, 36100005, 70000015, Ark.ROPE_LIFT, 400001007, Ark.DECENT_MYSTIC_DOOR_V, Ark.DECENT_SHARP_EYES_V, Ark.DECENT_HYPER_BODY_V, Ark.DECENT_SPEED_INFUSION_V, 11120006 -> {
        // Soul Pledge
                stats.remove(BaseStat.str)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.strX, slv))
            }
            70000044 -> { /*All Stat Increase*/
                stats.remove(BaseStat.str)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.strFX, slv))
            }
            80000047, 30020233 -> {
        // Hybrid Logic
                stats.remove(BaseStat.str)
                stats.put(BaseStat.allStatR, si.getValue(SkillStat.strR, slv))
            }
            80011224, 80000080, 80000085, 80000051, 80000046, 80000043, 80000032 -> {
        // Post Season Supporter
                stats.remove(BaseStat.dex)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.dexX, slv))
            }
            80002532, 80000565, 80000419, 71009002, 71009003 -> stats.put(BaseStat.mad, si.getValue(SkillStat.padX, slv)) /*Enhanced Lab Server Legion Block*/
            80000329 -> stats.put(BaseStat.invincibleAfterRevive, si.getValue(SkillStat.x, slv)) /*Spirit of Freedom*/
            80000333, 80000334, 80000335, 80000378 -> stats.put(BaseStat.invincibleAfterRevive, si.getValue(SkillStat.u, slv)) /*Spirit of Freedom (Warrior)*/
            80000582 -> { /*Adventurer Stats*/
                stats.remove(BaseStat.str)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.strX, slv))
                stats.put(BaseStat.mad, si.getValue(SkillStat.padX, slv))
            }
            80000133, 80000134, 80000135, 80000136 -> {
        // Superior Hunter
                stats.remove(BaseStat.str)
                stats.put(BaseStat.allStat, si.getValue(SkillStat.strX, slv))
                stats.put(BaseStat.mmp, si.getValue(SkillStat.mhpX, slv))
            }
            80002407, 80002408, 80002409, 80002410, 80002411, 80002412, 80002413, 80002414, 80002415, 80002416 -> {
        // Summon Parrot
                stats.put(BaseStat.pad, si.getValue(SkillStat.y, slv))
                stats.put(BaseStat.mad, si.getValue(SkillStat.y, slv))
                stats.put(BaseStat.nbd, si.getValue(SkillStat.y, slv))
                stats.put(BaseStat.ied, si.getValue(SkillStat.y, slv))
                stats.put(BaseStat.bd, si.getValue(SkillStat.y, slv))
                stats.put(BaseStat.cr, si.getValue(SkillStat.y, slv))
            }
            80000251 -> stats.put(BaseStat.runeBuffTimerR, 100) /*Rune Love power!; great..*/
            80000369, 20010294 -> stats.put(BaseStat.runeBuffTimerR, si.getValue(SkillStat.x, slv)) /*Evan Link*/
            80000370 -> stats.put(BaseStat.comboKillOrbExpR, si.getValue(SkillStat.x, slv)) /*Combo kill Blessing*/
            OzSkillHandler.TOWER_BOOST_RING -> stats.put(BaseStat.ozBoostR, si.getValue(SkillStat.x, slv))
            Kaiser.REALIGN_ATTACKER_MODE, Kaiser.REALIGN_ATTACKER_MODE_I, Kaiser.REALIGN_ATTACKER_MODE_II, Kaiser.REALIGN_ATTACKER_MODE_III, Kaiser.REALIGN_DEFENDER_MODE, Kaiser.REALIGN_DEFENDER_MODE_I, Kaiser.REALIGN_DEFENDER_MODE_II, Kaiser.REALIGN_DEFENDER_MODE_III, Kinesis.MENTAL_TEMPEST, Xenon.SUPPLY_SURPLUS, 22171073, 5921007, 5821004, 155120014, 21110000, NightLord.EXPERT_THROWING_STAR_HANDLING, 50001214, 42101002 -> stats.clear() /*Haku Reborn*/
            Mechanic.ROBOT_MASTERY -> stats.put(BaseStat.summonTimeR, si.getValue(SkillStat.y, slv))
            Paladin.SHIELD_MASTERY, Shadower.SHIELD_MASTERY -> stats.clear() /*stats are removed here, and given in the JobHandler'getJobBaseStat; TODO Haku Reborn(42101002); TODO Blessing of the Five Elements(40020000); TODO Deadly Fangs(112100010)     insta-kill chance; TODO Weapon Mastery(64100005)    more complex passive; TODO Critical Insight(25120214)  more complex passive; TODO  Magic Conversation (150000079  150010079)*/
            DarkKnight.FINAL_PACT_INFO, 142120011, 33110014, 112120014 -> stats.clear() /*Purr-Powered // TODO*/
        }
    }
    @JvmStatic
    fun isGrenadeSkill(skillID: Int): Boolean {
        // the client's 0x1411E2010: its rush-bomb list plus these; 11101030 and 14101029 send no grenade id in attacks
        return SkillConstants.isRushBombSkill(skillID)
                || skillID == 5300007
                || skillID == DawnWarrior.COSMIC_MATTER_FOLLOW_UP
                || skillID == NightWalker.SHADOW_SPARK_FINISHER
                || skillID == 27120211
                || skillID == 14111023
                || skillID == 400031003
                || skillID == 400031004
                || skillID == 64101008
                || skillID == 80011369
                || skillID == 80011370
                || skillID == Lara.WINDING_MOUNTAIN_RIDGE_1
                || skillID == Lara.WINDING_MOUNTAIN_RIDGE_2

/*                || skillID == 80011389
                || skillID == 80011390 || skillID == 400031036 || skillID == 42120000
                || skillID == Cadena.SUMMON_SHURIKEN
                || skillID == IceLightning.FROZEN_ORB;*/
    }
    @JvmStatic
    fun isLinkSkill(skillId: Int): Boolean {
        return getOriginalOfLinkedSkill(skillId) != 0
    }
    @JvmStatic
    fun isSummonedTeslaCoilAttack(skillID: Int): Boolean {
        return skillID == Mechanic.ROCK_N_SHOCK
    }
    @JvmStatic
    fun isSummonedVariableRectAttack(skillID: Int): Boolean {
        return skillID == Illium.REACTION_DESTRUCTION_II
    }
    @JvmStatic
    fun noEncodeAttack(skillID: Int): Boolean {
        // TEMPORARY : Just to prevent people from being able to purposely 38 others
        when (skillID) {
            Cadena.VETERAN_SHADOW_DEALER_FA, 400031025, 400031026, 400031027, 400031050, 400031059, 63111104, 63111004, 63111105, 63111106 -> return true /*Temporary fix for Remote 38 upon REMOTE_MELEE_ATTACK (SHAFT_BREAK_VACUUM_POSSESS)*/
            else -> return false
        }
    }
    @JvmStatic
    fun isNoEncodeSkillEffect(skillID: Int): Boolean {
        when (skillID) {
            Shadower.SHADOW_ASSAULT, Shadower.SHADOW_ASSAULT_2, Shadower.SHADOW_ASSAULT_3, Shadower.SHADOW_ASSAULT_4, DawnWarrior.EQUINOX_SLASH, Zero.CHRONO_BREAK -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isValidSkillForJobAndJobLevel(toSkillId: Int, chrJob: Int, jobLevel: Int): Boolean {
        val rootId = getSkillRootFromSkill(toSkillId)

        var jobLevelOfSkill = JobConstants.getJobLevel(rootId)
        if (JobConstants.isZero(SkillConstants.getSkillRootFromSkill(toSkillId))) {
            jobLevelOfSkill = JobConstants.getJobLevelByZeroSkillID(toSkillId).toInt()
        }

        return jobLevelOfSkill == jobLevel && isMatching(rootId, chrJob)
    }
    @JvmStatic
    fun isShootObjectSummon(skillID: Int): Boolean {
        return skillID == BattleMage.ALTAR_OF_ANNIHILATION || /*Altar of Annihilation*/
                skillID == Cadena.APOCALYPSE_CANNON_SUMMON || /*Apocalypse Cannon*/
                skillID == Illium.TEMPLAR_KNIGHT || /*Templar Knight*/
                skillID == 400031047 || /*Relic Unbound (Deluge)*/
                skillID == 400031049; /*Relic Unbound (Burst)*/
    }
    @JvmStatic
    fun isIgnoreDRSkill(skillID: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillID)
        return ((si != null && si.isIgnoreCounter())
                || (si != null && si.isFinalAttack())
                || isSummon(skillID)
                || isShootObj(skillID)
                || isAffectedArea(skillID)
                || isForceAtomSkill(skillID)
                || skillID == BowMaster.ARROW_PLATTER_TURRET
                || skillID == DemonSlayer.DARK_METAMORPHOSIS
        )
    }
    @JvmStatic
    fun isSoulSkill(skillID: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillID)
        if (si == null) {
            return false
        }
        return si.getValue(SkillStat.soulmpCon, 1) > 0
    }
    @JvmStatic
    fun getDecentSkillByItemOption(itemOption: Int, jobId: Int): Int {
        val je = JobConstants.JobEnum.getJobById(jobId)
        if (je == null) {
            return 0
        }
        val beginnerJobId = je.getBeginnerJobId() * 10000
        when (itemOption) {
            31001 -> return beginnerJobId + 8000 /*Haste*/
            31002 -> return beginnerJobId + 8001 /*Mystic Door*/
            31003 -> return beginnerJobId + 8002 /*Sharp Eyes*/
            31004 -> return beginnerJobId + 8003 /*Hyper Body*/
            41005 -> return beginnerJobId + 8004 /*Combat Orders*/
            41006 -> return beginnerJobId + 8005 /*Advanced Blessing*/
            41007 -> return beginnerJobId + 8006 /*Speed Infusion*/
        }
        return 0
    }
    @JvmStatic
    fun getDecentSkillBySocketOption(socketOption: Int, jobId: Int): Int {
        val je = JobConstants.JobEnum.getJobById(jobId)
        if (je == null) {
            return 0
        }
        val beginnerJobId = je.getBeginnerJobId() * 10000
        when (socketOption) {
            3370 -> return beginnerJobId + 8000 /*Haste*/
            3380 -> return beginnerJobId + 8001 /*Mystic Door*/
            3390 -> return beginnerJobId + 8002 /*Sharp Eyes*/
            3400 -> return beginnerJobId + 8003 /*Hyper Body*/
            4470 -> return beginnerJobId + 8004 /*Combat Orders*/
            4480 -> return beginnerJobId + 8005 /*Advanced Blessing*/
            4490 -> return beginnerJobId + 8006 /*Speed Infusion*/
        }
        return 0
    }
    @JvmStatic
    fun isNotIncreasedByRate(skillId: Int): Boolean {
        return NO_RATE_HYPER_STAT_SKILLS.contains(skillId)
    }
    @JvmStatic
    fun getKeyModeByBtSkill(skillId: Int): Int {
        when (skillId / 10000) {
            11200 -> return 1 /*Bear*/
            11210 -> return 2 /*Leopard*/
            11211 -> return 3 /*Bird*/
            11212 -> return 4 /*Cat*/
            else -> return 0
        }
    }

    /**
    * @return whether the cooldown is a server-side timer rather than a real skill's cooldown (negative ids, the
    * Xenon pod, the rune power, Adele's Order): resetting every cooldown must leave these alone
     */
    @JvmStatic
    fun isInternalCooltime(skillId: Int): Boolean {
        if (skillId <= 0) {
            return true
        }
        when (skillId) {
            SkillConstants.XENON_POD_FOR_COOLDOWN, RuneStone.SEALED_RUNE_POWER, RuneStone.FAILED_RUNE_POWER, Adele.ORDER -> return true
        }
        return false
    }

    /** The cooldowns a boss waiting room leaves running: Decent Sharp Eyes / Hyper Body / Combat Orders, Erda Shower, Weapon Aura. */
    val KEPT_ON_WAITING_ROOM_ENTRY: MutableSet<Int> = mutableSetOf(
        Job.DECENT_SHARP_EYES_V, Job.DECENT_HYPER_BODY_V, Job.DECENT_COMBAT_ORDERS_V, Job.ERDA_SHOWER,
        Job.WEAPON_AURA
    )
    @JvmStatic
    fun isKeptOnWaitingRoomEntry(skillId: Int): Boolean {
        return isInternalCooltime(skillId) || KEPT_ON_WAITING_ROOM_ENTRY.contains(skillId)
    }
    @JvmStatic
    fun isNoCooltimeResetSkill(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return true
        }

        if (isInternalCooltime(skillId) || skillId == AngelicBuster.SOUL_RESONANCE) {
            return true
        }

        // the skill data marks the skills whose cooldown can't be reset (notCooltimeReset): 12 of the 150 hyper skills
        // with a cooldown, and 245 of the 249 5th job skills with one
        return si.isNotCooltimeReset() || si.getvSkill().toInt() != 0
    }
    @JvmStatic
    fun isNoBuffDurationAppliedSkill(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return false
        }

        if (isOzRingSkill(skillId)) {
            return true
        }

        return si.isNotIncBuffDuration() || si.getHyper() != 0 || si.getvSkill().toInt() != 0 || skillId < 0; /*Item Buff*/
    }
    @JvmStatic
    fun isNoCooltimeReductionAppliedSkill(skillId: Int): Boolean {
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return true
        }

        if (isOzRingSkill(skillId) || si.isNotCooltimeReduce()) { /*the data's notCooltimeReduce flag*/
            return true
        }

        when (skillId) {
            Ark.ABYSSAL_RECALL_2 -> return true
        }

        // the skill data marks the skills cooldown reductions don't apply to (notCooltimeReduce, 4 hyper skills)
        return false
    }
    @JvmStatic
    fun getReduceCooltimeRforSkillId(chr: Char, skillId: Int): Int {
        var cooldownReductionR = 0
        val si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return cooldownReductionR
        }

        for (psdSkillOrigin in si.getPsdSkillsOrigin()) {
            val psdSi = SkillData.getSkillInfoById(psdSkillOrigin)
            if (!chr.hasSkill(psdSkillOrigin) || psdSi == null) {
                continue
            }
            val psdSlv = chr.getSkillLevel(psdSkillOrigin)
            if (psdSi.isPsd() && psdSi.getValue(SkillStat.coolTimeR, psdSlv) > 0) {
                cooldownReductionR += psdSi.getValue(SkillStat.coolTimeR, psdSlv)
            }
        }
        return cooldownReductionR
    }
    @JvmStatic
    fun getIncStatByMakingSkill(makingSkillId: Int): Stat {
        when (makingSkillId) {
            HERBALISM_SKILL -> return Stat.senseEXP
            MINING_SKILL -> return Stat.willEXP
            else -> return Stat.craftEXP
        }
    }
    @JvmStatic
    fun getMapleWarriorSkillByJob(job: Int): Int {
        var jobEnum = JobConstants.JobEnum.getJobById(job)
        if (jobEnum == null) {
            return 0
        }
        when (jobEnum) {
            JobConstants.JobEnum.HERO -> return Hero.MAPLE_WARRIOR_HERO
            JobConstants.JobEnum.PALADIN -> return Paladin.MAPLE_WARRIOR_PALADIN
            JobConstants.JobEnum.DARK_KNIGHT -> return DarkKnight.MAPLE_WARRIOR_DARK_KNIGHT
            JobConstants.JobEnum.FP_ARCHMAGE -> return FirePoison.MAPLE_WARRIOR_FP
            JobConstants.JobEnum.IL_ARCHMAGE -> return IceLightning.MAPLE_WARRIOR_IL
            JobConstants.JobEnum.BISHOP -> return Bishop.MAPLE_WARRIOR_BISH
            JobConstants.JobEnum.BOWMASTER -> return BowMaster.MAPLE_WARRIOR_BOW
            JobConstants.JobEnum.MARKSMAN -> return Marksman.MAPLE_WARRIOR_XBOW
            JobConstants.JobEnum.PATHFINDER_4 -> return Pathfinder.MAPLE_WARRIOR_PF
            JobConstants.JobEnum.NIGHT_LORD -> return NightLord.MAPLE_WARRIOR_NL
            JobConstants.JobEnum.SHADOWER -> return Shadower.MAPLE_WARRIOR_SHAD
            JobConstants.JobEnum.BLADE_MASTER -> return BladeMaster.MAPLE_WARRIOR_DB
            JobConstants.JobEnum.BUCCANEER -> return Buccaneer.MAPLE_WARRIOR_BUCC
            JobConstants.JobEnum.CORSAIR -> return Corsair.MAPLE_WARRIOR_SAIR
            JobConstants.JobEnum.CANNON_MASTER -> return Cannoneer.MAPLE_WARRIOR_CANNON
            JobConstants.JobEnum.JETT_4 -> return Jett.MAPLE_WARRIOR_JETT
            JobConstants.JobEnum.DAWN_WARRIOR_4 -> return DawnWarrior.CALL_OF_CYGNUS_DW
            JobConstants.JobEnum.BLAZE_WIZARD_4 -> return BlazeWizard.CALL_OF_CYGNUS_BW
            JobConstants.JobEnum.WIND_ARCHER_4 -> return WindArcher.CALL_OF_CYGNUS_WA
            JobConstants.JobEnum.NIGHT_WALKER_4 -> return NightWalker.CALL_OF_CYGNUS_NW
            JobConstants.JobEnum.THUNDER_BREAKER_4 -> return ThunderBreaker.CALL_OF_CYGNUS_TB
            JobConstants.JobEnum.ARAN_4 -> return Aran.MAPLE_WARRIOR_ARAN
            JobConstants.JobEnum.EVAN_4 -> return Evan.MAPLE_WARRIOR_EVAN
            JobConstants.JobEnum.MERCEDES_4 -> return Mercedes.MAPLE_WARRIOR_MERC
            JobConstants.JobEnum.PHANTOM_4 -> return Phantom.MAPLE_WARRIOR_PH
            JobConstants.JobEnum.SHADE_4 -> return Shade.MAPLE_WARRIOR_SH
            JobConstants.JobEnum.LUMINOUS_4 -> return Luminous.MAPLE_WARRIOR_LUMI
            JobConstants.JobEnum.DEMON_SLAYER_4 -> return DemonSlayer.MAPLE_WARRIOR_DS
            JobConstants.JobEnum.DEMON_AVENGER_4 -> return DemonAvenger.MAPLE_WARRIOR_DA
            JobConstants.JobEnum.BATTLE_MAGE_4 -> return BattleMage.MAPLE_WARRIOR_BAM
            JobConstants.JobEnum.WILD_HUNTER_4 -> return WildHunter.MAPLE_WARRIOR_WH
            JobConstants.JobEnum.MECHANIC_4 -> return Mechanic.MAPLE_WARRIOR_MECH
            JobConstants.JobEnum.BLASTER_4 -> return Blaster.MAPLE_WARRIOR_BLASTER
            JobConstants.JobEnum.XENON_4 -> return Xenon.MAPLE_WARRIOR_XENON
            JobConstants.JobEnum.HAYATO_4 -> return Hayato.AKATSUKI_WARRIOR
            JobConstants.JobEnum.KANNA_4 -> return Kanna.AKATSUKI_HERO_KANNA
            JobConstants.JobEnum.MIHILE_4 -> return Mihile.CALL_OF_CYGNUS_MIHILE
            JobConstants.JobEnum.KAISER_4 -> return Kaiser.NOVA_WARRIOR_KAISER
            JobConstants.JobEnum.CADENA_4 -> return Cadena.NOVA_WARRIOR_CADENA
            JobConstants.JobEnum.KAIN_4 -> return Kain.NOVA_WARRIOR
            JobConstants.JobEnum.ADELE_4 -> return Adele.LEF_WARRIOR
            JobConstants.JobEnum.ANGELIC_BUSTER_4 -> return AngelicBuster.NOVA_WARRIOR_AB
            JobConstants.JobEnum.ZERO_4 -> return Zero.RHINNES_PROTECTION
            JobConstants.JobEnum.BEAST_TAMER_4 -> return BeastTamer.MAPLE_GUARDIAN
            JobConstants.JobEnum.KINESIS_4 -> return Kinesis.PRESIDENTS_ORDERS
            JobConstants.JobEnum.ILLIUM_4 -> return Illium.HERO_OF_THE_FLORA
            JobConstants.JobEnum.ARK_4 -> return Ark.HERO_OF_THE_FLORA
            JobConstants.JobEnum.HO_YOUNG_4 -> return HoYoung.ANIMA_WARRIOR
            JobConstants.JobEnum.LARA_4 -> return Lara.ANIMA_WARRIOR

            else -> {}        }
        return 0
    }
    @JvmStatic
    fun isJobHandledVehicleSkill(skillId: Int): Boolean {
        when (skillId) {
            Mercedes.SYLVIDIAS_FLIGHT, Evan.DRAGON_MASTER, Evan.DRAGON_MASTER_2, Jett.ANTI_GRAVITY_CYCLE_SUMMON -> return true
        }
        return false
    }
    @JvmStatic
    fun isMultilateral(skillId: Int): Boolean {
        return     skillId == 30020234
                || skillId == 36000004
                || skillId == 36100007
                || skillId == 36110007
                || skillId == 36120010
                || skillId == 36120016
    }
    @JvmStatic
    fun isLowerStackCTS(cts: CharacterTemporaryStat): Boolean {
        return getStackByCTS(cts, Option()) != -1337
    }
    @JvmStatic
    fun getStackByCTS(cts: CharacterTemporaryStat, o: Option): Int {
        when (cts) {
            CharacterTemporaryStat.RoyalGuardState -> return o.nOption

            else -> {}        }

        return -1337
    }
    @JvmStatic
    fun isStackingSummon(skillID: Int): Boolean {
        return NightWalker.isShadowBatSummon(skillID) ||
                skillID == Adele.ETHER_CRYSTAL
    }

    // Skills that require a server-sided timer.
    @JvmStatic
    fun isTimerSkill(skillId: Int): Boolean {
        return skillId == Mihile.SELF_RECOVERY || skillId == Kaiser.SELF_RECOVERY
                || skillId == Adele.ATTRIBUTE || skillId == Hero.SELF_RECOVERY
                || skillId == DemonSlayer.MAX_FURY || skillId == DawnWarrior.WILL_OF_STEEL
                || skillId == Mercedes.ELVEN_HEALING || skillId == Cadena.MUSCLE_MEMORY_FINALE
                || skillId == 2120004 || skillId == 2220004 || skillId == 2320004; /*Infinity (passive)*/
    }
    @JvmStatic
    fun isBroadcastSkillUseRequest(skillID: Int): Boolean {
        return skillID == Cadena.CHAIN_ARTS_VOID_STRIKE_ATTACK
    }
    @JvmStatic
    fun isDecentSpeedInfusion(skillId: Int): Boolean {
        when (skillId) {
            40028006, 30008006, 30018006, 140008006, 150018006, 150028006, 30028006, 40018006, 150008006, 50008006, 8006, 20038006, 110008006, 20028006, 10008006, 20018006, 20008006, 130008006, 20058006, 100008006, 20048006, 60018006, 160008006, 60008006, 60028006, 400001006, 160018006 -> return true /*Decent Speed Infusion*/
        }
        return false
    }
    @JvmStatic
    fun isDecentHolySymbol(skillId: Int): Boolean {
        when (skillId) {
            else -> {
            }
        }
        return false
    }
    @JvmStatic
    fun isDecentSharpEyes(skillId: Int): Boolean {
        when (skillId) {
            40028002, 30008002, 30018002, 140008002, 150018002, 150028002, 30028002, 40018002, 150008002, 50008002, 8002, 20038002, 110008002, 20028002, 10008002, 20018002, 20008002, 130008002, 20058002, 20048002, 100008002, 60018002, 160008002, 60008002, 60028002, 400001002, 160018002 -> return true /*Decent Sharp Eyes*/
        }
        return false
    }
    @JvmStatic
    fun isDecentMysticDoor(skillId: Int): Boolean {
        when (skillId) {
            40028001, 30008001, 140008001, 30018001, 150018001, 150028001, 30028001, 150008001, 40018001, 50008001, 20038001, 8001, 110008001, 20028001, 10008001, 20018001, 20008001, 130008001, 20058001, 20048001, 100008001, 60018001, 160008001, 60008001, 60028001, 400001001, 160018001 -> return true /*Decent Mystic Door*/
        }
        return false
    }
    @JvmStatic
    fun isDecentHyperBody(skillId: Int): Boolean {
        when (skillId) {
            40028003, 30008003, 30018003, 140008003, 150018003, 150028003, 30028003, 40018003, 150008003, 50008003, 20038003, 8003, 110008003, 20028003, 10008003, 20018003, 20008003, 130008003, 20058003, 20048003, 100008003, 60018003, 160008003, 60008003, 60028003, 400001003, 160018003 -> return true /*Decent Hyper Body*/
        }
        return false
    }
    @JvmStatic
    fun isDecentHaste(skillId: Int): Boolean {
        when (skillId) {
            40028000, 30008000, 140008000, 30018000, 150018000, 30028000, 150008000, 40018000, 50008000, 8000, 20038000, 110008000, 20028000, 10008000, 20018000, 20008000, 130008000, 20058000, 20048000, 100008000, 60018000, 160008000, 150028000, 60008000, 60028000, 160018000 -> return true /*Decent Haste*/
        }
        return false
    }
    @JvmStatic
    fun isDecentCombatOrders(skillId: Int): Boolean {
        when (skillId) {
            40028004, 30008004, 140008004, 30018004, 150018004, 30028004, 150008004, 40018004, 50008004, 8004, 20038004, 110008004, 20028004, 10008004, 20018004, 20008004, 130008004, 20058004, 100008004, 20048004, 60018004, 160008004, 60008004, 60028004, 150028004, 400001004, 160018004 -> return true /*Decent Combat Orders*/
        }
        return false
    }
    @JvmStatic
    fun isDecentAdvBlessing(skillId: Int): Boolean {
        when (skillId) {
            40028005, 30008005, 140008005, 30018005, 150018005, 30028005, 150008005, 40018005, 50008005, 20038005, 8005, 110008005, 20028005, 10008005, 20018005, 20008005, 130008005, 20058005, 100008005, 20048005, 60018005, 160008005, 60008005, 60028005, 150028005, 400001005, 160018005 -> return true /*Decent Advanced Blessing*/
        }
        return false
    }
    @JvmStatic
    fun isExclusiveSpellSkill(skillId: Int): Boolean {
        when (skillId) {
            Ark.EXCLUSIVE_SPELL_KAISER, Ark.EXCLUSIVE_SPELL_AB, Ark.EXCLUSIVE_SPELL_CADENA, Ark.EXCLUSIVE_SPELL_ILLIUM, Ark.EXCLUSIVE_SPELL_ARK, Ark.EXCLUSIVE_SPELL_ADELE, Ark.EXCLUSIVE_SPELL_HOYOUNG, Ark.EXCLUSIVE_SPELL_LARA, Ren.EXCLUSIVE_SPELL, Lethe.EVER_BURNING_EMBER -> return true
        }
        return false
    }
    @JvmStatic
    fun getExclusiveSpellSkillByJob(job: Int): Int {
        val jobEnum = JobConstants.JobEnum.getJobById(job)
        if (jobEnum == null) {
            return 0
        }
        var skillId = jobEnum.getBeginnerJobId() * 10000 + 1005
        if (!isExclusiveSpellSkill(skillId)) {
            return 0
        }
        return skillId
    }

    /** v272 String.wz: "Enemies hit by this will resist stuns for 90 seconds" (nine skills; Binding Darkness: bosses and regular monsters). */
    @JvmStatic
    fun givesStunResist(skillId: Int): Boolean {
        when (skillId) {
            12111022, Paladin.SMITE_SHIELD, 2221002, IceLightning.FREEZING_BREATH, Luminous.ARMAGEDDON, DemonSlayer.BINDING_DARKNESS, DemonAvenger.BLOOD_PRISON, Xenon.ENTANGLISH_LASH, 142121031 -> return true
            else -> return false
        }
    }
    @JvmStatic
    fun isSeparateIncapacitateSkillId(skillId: Int): Boolean {
        // Skills that have their own specific stun cooldown.
        return skillId == Zero.CRITICAL_BIND
                || skillId == ItemSkillHandler.LUCIDS_NIGHTMARE
                || skillId == HexaSkillHandler.SOL_HECATE_STYX_BIND
                || SkillData.getSuperBind(skillId) != null
    }
    @JvmStatic
    fun isBodyAttack(skillId: Int): Boolean {
        when (skillId) {
            DemonSlayer.DARK_METAMORPHOSIS, Buccaneer.LORD_OF_THE_DEEP, DemonAvenger.DIMENSIONAL_SWORD_ATTACK, Adele.STORM, Paladin.HAMMERS_OF_THE_RIGHTEOUS, Paladin.HAMMERS_OF_THE_RIGHTEOUS_2, DarkKnight.DARKNESS_AURA, DarkKnight.DARKNESS_AURA_2, Xenon.OMEGA_BLASTER, Kaiser.DRAGON_BLAZE -> return true
        }
        return false
    }
    @JvmStatic
    fun isSecondAtom(skillId: Int): Boolean {
        var si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return false
        }

        return si.getSecondAtomInfos().size > 0
    }
    @JvmStatic
    fun isMultiAttackSkill(skillId: Int): Boolean {
        when (skillId) {
            BladeMaster.BLADES_OF_DESTINY, IceLightning.JUPITER_THUNDER, DawnWarrior.FLARE_SLASH_MOON, DawnWarrior.FLARE_SLASH_SUN, Shadower.SHADOW_ASSAULT, Shadower.TRICKBLADE_FINISHER, Corsair.DEATH_TRIGGER, Aran.MAHAS_CARNAGE, BeastTamer.AERIAL_RELIEF, BeastTamer.AERIAL_RELIEF_2, BeastTamer.AERIAL_RELIEF_3, Kain.CHASING_SHOT, Corsair.NAUTILUS_ASSAULT, Lara.LANDS_CONNECTION_PASSIVE_1, Lara.LANDS_CONNECTION_PASSIVE_2, Lara.LANDS_CONNECTION_PASSIVE_3, Lara.LANDS_CONNECTION_PASSIVE_4, Lara.LANDS_CONNECTION_PASSIVE_5, Lara.SURGING_ESSENCE -> return true
        }
        return false
    }

    // Skills where we only ignore the cooldown if they come from an Attack Request
    @JvmStatic
    fun isIgnoreCooldownAttack(skillId: Int): Boolean {
        when (skillId) {
            RuneStone.LIBERATE_THE_RUNE_OF_IGNITION, Job.CONVERSION_OVERDRIVE, Job.CONVERSION_OVERDRIVE_ATTACK, Bishop.HEAL, BowMaster.ARROW_PLATTER_TURRET, Shadower.SHADOW_VEIL, BladeMaster.CHAINS_OF_HELL, Corsair.BROADSIDE_BLACK_BARK, Corsair.BROADSIDE_SUMMON, Corsair.HEXA_BROADSIDE_SUMMON, Cannoneer.MONKEY_FURY, DawnWarrior.CELESTIAL_DANCE_MOON, DawnWarrior.CELESTIAL_DANCE_SUN, DawnWarrior.EQUINOX_SLASH, Luminous.LIBERATION_ORB_DARK_BULLET, Luminous.LIBERATION_ORB_LIGHT_ZONE, Luminous.LIBERATION_ORB_BALANCE_ATTACK, Luminous.LIBERATION_ORB_IMBALANCE_ATTACK, Cadena.MUSCLE_MEMORY_I_ATTACK, Cadena.MUSCLE_MEMORY_II_ATTACK, Cadena.MUSCLE_MEMORY_III_ATTACK, Cadena.CHAIN_ARTS_VOID_STRIKE_ATTACK, AngelicBuster.SUPREME_SUPERNOVA, AngelicBuster.SPARKLE_BURST, AngelicBuster.TRINITY_FUSION, AngelicBuster.SUPER_STAR_SPOTLIGHT, Adele.GATHERING, Adele.BLOSSOM, Adele.LEGACY_RESTORATION, Ark.ENDLESSLY_STARVING_BEAST, Lara.ABSORPTION_RIVER_PUDDLE_DOUSE_ACTIVE_2, Lara.ABSORPTION_FIERCE_WIND_ACTIVE_2, Illium.CRYSTAL_GATE_PORTAL_ATTACK -> return true
        }
        return false
    }

    // Skills that have another effect whilst in cooldown. Thus, cannot be ignored if on cooldown.
    @JvmStatic
    fun isUseWhileCooldownSkill(skillId: Int): Boolean {
        when (skillId) {
            Zero.CHRONO_BREAK, Phantom.SHROUD_WALK, DemonAvenger.DEMONIC_BLAST_HOLDDOWN, Illium.CRYSTAL_GATE, BowMaster.QUIVER_BARRAGE_ATOM -> return true
        }
        return false
    }
    @JvmStatic
    fun isPutCooldownButBypassCheckSkill(skillId: Int): Boolean {
        when (skillId) {
            Job.LAST_RESORT, Mihile.SHIELD_OF_LIGHT, Hero.BURNING_SOUL_BLADE, Zero.CHRONO_BREAK, Adele.ETHER_CRYSTAL -> return true
        }
        return false
    }
    @JvmStatic
    fun getDamageSkillStat(skillId: Int, attackHeader: OutHeader): SkillStat {
        when (skillId) {
            Mechanic.GIANT_ROBOT_SG_88 -> {
                if (attackHeader == OutHeader.REMOTE_BODY_ATTACK) {
                return SkillStat.y
                }
            }
        }

        return SkillStat.damage
    }
    @JvmStatic
    fun isOrbitalFlameSkill(skillId: Int): Boolean {
        return skillId == BlazeWizard.ORBITAL_FLAME_ATOM
                || skillId == BlazeWizard.GREATER_ORBITAL_FLAME_ATOM
                || skillId == BlazeWizard.GRAND_ORBITAL_FLAME_ATOM
                || skillId == BlazeWizard.FINAL_ORBITAL_FLAME_ATOM
    }
    @JvmStatic
    fun isShowCooltimeInBuffBarSkill(skillId: Int): Boolean {
        when (skillId) {
            NightLord.THROW_BLASTING_CD, Buccaneer.TIME_LEAP, RuneStone.SEALED_RUNE_POWER, RuneStone.FAILED_RUNE_POWER, Bishop.HOLY_MAGIC_SHELL_COOLTIME, Bishop.HEAVENS_DOOR_SKILL_USE -> return true
        }
        return false
    }
    @JvmStatic
    fun isKainShadowStep(skillID: Int): Boolean {
        return skillID == 63001005 || skillID == 63001002 || skillID == 63001003
    }
    @JvmStatic
    fun isOzRingSkill(skillId: Int): Boolean {
        when (skillId) {
            OzSkillHandler.RING_OF_RESTRAINT, OzSkillHandler.ULTIMATUM_RING, OzSkillHandler.LIMIT_RING, OzSkillHandler.HEALTH_CUT_RING, OzSkillHandler.MANA_CUT_RING, OzSkillHandler.DURABILITY_RING, OzSkillHandler.CRITICAL_DAMAGE_RING, OzSkillHandler.CRITICAL_DEFENSE_RING, OzSkillHandler.CRITICAL_SHIFT_RING, OzSkillHandler.STANCE_SHIFT_RING, OzSkillHandler.TOTTALING_RING, OzSkillHandler.LEVEL_JUMP_S_RING, OzSkillHandler.LEVEL_JUMP_D_RING, OzSkillHandler.LEVEL_JUMP_I_RING, OzSkillHandler.LEVEL_JUMP_L_RING, OzSkillHandler.WEAPON_JUMP_S_RING, OzSkillHandler.WEAPON_JUMP_D_RING, OzSkillHandler.WEAPON_JUMP_I_RING, OzSkillHandler.WEAPON_JUMP_L_RING, OzSkillHandler.SWIFT_RING, OzSkillHandler.OVERDRIVE_RING, OzSkillHandler.BERSERKER_RING, OzSkillHandler.REFLECTIVE_RING, OzSkillHandler.CLEANSING_RING, OzSkillHandler.RISK_TAKER_RING, OzSkillHandler.CRISIS_H_RING, OzSkillHandler.CRISIS_M_RING, OzSkillHandler.CRISIS_HM_RING, OzSkillHandler.CLEAN_STANCE_RING, OzSkillHandler.CLEAN_DEFENCE_RING, OzSkillHandler.TOWER_BOOST_RING -> return true
        }
        return false
    }
    @JvmStatic
    fun getMaxHpFromStarForceConversion(chuc: Int): Int {
        if (chuc <= 0) {
            return 0
        }

        if (chuc <= 15) {
            return chuc * 35; /*0~15 => 35 per star*/
        } else if (chuc <= 35) {
            return chuc * 60; /*16~35 => 60 per star*/
        } else if (chuc <= 60) {
            return chuc * 80; /*36~60 => 80 per star*/
        } else if (chuc <= 100) {
            return chuc * 100; /*61~100 => 100 per star*/
        } else if (chuc <= 140) {
            return chuc * 120; /*101~140 => 120 per star*/
        } else if (chuc <= 150) {
            return chuc * 135; /*141~150 => 135 per star*/
        } else if (chuc <= 175) {
            return chuc * 138; /*151~175 => 138 per star*/
        } else if (chuc <= 200) {
            return chuc * 140; /*176~200 => 140 per star*/
        } else if (chuc <= 220) {
            return chuc * 142; /*201~220 => 142 per star*/
        } else if (chuc <= 250) {
            return chuc * 144; /*221~250 => 144 per star*/
        } else if (chuc <= 270) {
            return chuc * 146; /*251~270 => 146 per star*/
        } else if (chuc <= 290) {
            return chuc * 148; /*271~290 => 148 per star*/
        } else if (chuc <= 310) {
            return chuc * 150; /*291~310 => 150 per star*/
        } else if (chuc <= 320) {
            return chuc * 152; /*311~320 => 152 per star*/
        } else if (chuc <= 330) {
            return chuc * 154; /*321~330 => 154 per star*/
        } else if (chuc <= 340) {
            return chuc * 156; /*331~340 => 156 per star*/
        } else if (chuc <= 350) {
            return chuc * 158; /*341~350 => 158 per star*/
        } else if (chuc <= 360) {
            return chuc * 160; /*351~360 => 160 per star*/
        } else if (chuc <= 370) {
            return chuc * 162; /*361~370 => 162 per star*/
        } else if (chuc <= 380) {
            return chuc * 164; /*371~380 => 164 per star*/
        } else if (chuc <= 390) {
            return chuc * 166; /*381~390 => 166 per star*/
        } else {
            return chuc * 168
        }
    }
    @JvmStatic
    fun isBeastTamerBearSkill(skillId: Int): Boolean {
        return getSkillRootFromSkill(skillId) == JobConstants.JobEnum.BEAST_TAMER_1.getJobId()
    }
    @JvmStatic
    fun isBeastTamerLeopardSkill(skillId: Int): Boolean {
        return getSkillRootFromSkill(skillId) == JobConstants.JobEnum.BEAST_TAMER_2.getJobId()
    }
    @JvmStatic
    fun isBeastTamerHawkSkill(skillId: Int): Boolean {
        return getSkillRootFromSkill(skillId) == JobConstants.JobEnum.BEAST_TAMER_3.getJobId()
    }
    @JvmStatic
    fun isBeastTamerCatSkill(skillId: Int): Boolean {
        return getSkillRootFromSkill(skillId) == JobConstants.JobEnum.BEAST_TAMER_4.getJobId()
    }
    @JvmStatic
    fun getCooldownBySkillId(skillId: Int): Int {
        var si = SkillData.getSkillInfoById(skillId)
        if (si == null) {
            return 0
        }

        // Don't forget SkillConstants::getCooltimeSkillStat
        if (skillId == DemonAvenger.DEMONIC_FRENZY) {
            return si.getValue(SkillStat.z, 1)
        }
        return 0
    }
    @JvmStatic
    fun isFlySkill(skillId: Int): Boolean {
        return skillId == Evan.DRAGON_MASTER || skillId == HoYoung.NIMBUS_CLOUD ||
                skillId == BeastTamer.FLY || skillId == Jett.ANTI_GRAVITY_CYCLE_SUMMON ||
                skillId == Mechanic.BOOSTER_ONLINE || skillId == Kinesis.KINETIC_JAUNT ||
                skillId == Xenon.LIBERTY_BOOSTERS || skillId == Ark.FLOAT ||
                skillId == Illium.CRYSTALLINE_WINGS_FLY || skillId == Illium.WINGS_OF_GLORY
    }
    @JvmStatic
    fun getNotWzLinkedAttackCountSkill(skillId: Int): Int {
        when (skillId) {
            IceLightning.CHAIN_LIGHTNING -> return 2220048
            Mihile.RADIANT_CROSS -> return 51120058 /*Radiant Cross - Extra Strike*/
        }

        return 0
    }

    /**
    * Hits the client sends per monster on top of a skill's attackCount. Surge Bolt's data says 12, but the v272 client
    * sends 13 on every cast (the bolt and its 12 strikes), with or without any hyper skill.
     */
    @JvmStatic
    fun getClientExtraHits(skillId: Int): Int {

return if (skillId == Marksman.SURGE_BOLT) 1 else 0
    }

    /**
    * Contributed by Arixal (from GitLab).
    *
    * The skill a character must have learned for this cooltime skill to go on cooldown, for a cooltime that's on a
    * hidden skill nobody learns.
     */
    @JvmStatic
    fun getCooltimeLevelSkillID(cooltimeSkillId: Int): Int {
        when (cooltimeSkillId) {
            Ren.BURROWING_EARTH_EFF -> return Ren.BURROWING_EARTH /*Enhanced forms: only these go on cooldown, the normal form they come from stays free to use*/
            Bishop.HEXA_BIG_BANG_HOLY_EXPLOSION -> return Bishop.HEXA_BIG_BANG
            BowMaster.HEXA_ARROW_STREAM_ENHANCED -> return BowMaster.HEXA_ARROW_STREAM
            NightWalker.HEXA_QUINTUPLE_STAR_JET_BLACK -> return NightWalker.HEXA_QUINTUPLE_STAR
            ThunderBreaker.HEXA_THUNDERBOLT_THUNDER_SLASH -> return ThunderBreaker.HEXA_THUNDERBOLT
            Adele.HEXA_CLEAVE_2 -> return Adele.HEXA_CLEAVE
            BladeMaster.FURY_JET -> return BladeMaster.HEXA_BLADE_FURY
        }
        return getOriginalSkillForSlv(cooltimeSkillId); /*e.g. Erda Fountain's level is Erda Shower's*/
    }
    @JvmStatic
    fun getOriginalSkillForSlv(skillId: Int): Int {
        when (skillId) {
            21121055, 21121056 -> return 21121054
            21141010, 21141011 -> return 21141009
            Job.ERDA_FOUNTAIN -> return Job.ERDA_SHOWER
            HexaSkillHandler.SOL_JANUS_DAWN, HexaSkillHandler.SOL_JANUS_DAWN_2, HexaSkillHandler.SOL_JANUS_DAWN_3 -> return HexaSkillHandler.SOL_JANUS /*Skill.wz VsubSkill: Time Binder comes with Sadalsuud and uses its level, as the client does*/
            net.swordie.ms.client.jobs.shine.SiaAstelle.STELLAR_XII_SADALSUUD_FUSION, net.swordie.ms.client.jobs.shine.SiaAstelle.SADALSUUD_BURST, net.swordie.ms.client.jobs.shine.SiaAstelle.TIME_BINDER -> return net.swordie.ms.client.jobs.shine.SiaAstelle.STELLAR_XII_SADALSUUD /*Stellagram Fusion casts: the fusion id is never learned (no SP of its own), its level is the plain skill's; (the client sends 0 for it, and Algol's summon then came out at level 0: no icon, no hits)*/
            SiaAstelle.STELLAR_ANTARES_FUSION -> return SiaAstelle.STELLAR_ANTARES
            SiaAstelle.SHINE_STELLAR_ANTARES_FUSION -> return SiaAstelle.SHINE_STELLAR_ANTARES
            SiaAstelle.STELLAR_ALGOL_FUSION -> return SiaAstelle.STELLAR_ALGOL
            SiaAstelle.HEXA_ALGOL_FUSION -> return SiaAstelle.HEXA_ALGOL
            SiaAstelle.STELLAR_ALCHIBA_FUSION -> return SiaAstelle.STELLAR_ALCHIBA
            SiaAstelle.STELLAR_BELLATRIX_2 -> return SiaAstelle.STELLAR_BELLATRIX
            SiaAstelle.STELLAR_FOMALHAUT_FUSION -> return SiaAstelle.STELLAR_FOMALHAUT
            SiaAstelle.HEXA_FOMALHAUT_FUSION -> return SiaAstelle.HEXA_FOMALHAUT
            SiaAstelle.STELLAR_IZAR_FUSION -> return SiaAstelle.STELLAR_IZAR
            SiaAstelle.STELLAR_VEGA_FUSION -> return SiaAstelle.STELLAR_VEGA
            SiaAstelle.SADALMELIK_FUSION -> return SiaAstelle.SADALMELIK
            SiaAstelle.STELLAR_CANOPUS_FUSION -> return SiaAstelle.STELLAR_CANOPUS
            SiaAstelle.STELLAR_CAPELLA_2 -> return SiaAstelle.STELLAR_CAPELLA
            SiaAstelle.STELLAR_XI_SIRIUS_FUSION -> return SiaAstelle.STELLAR_XI_SIRIUS /*Vega's wings and Fomalhaut's conches are what the client attacks with after the cast*/
            SiaAstelle.VEGA_WINGS, SiaAstelle.VEGA_FUSION_WINGS -> return SiaAstelle.STELLAR_VEGA
            SiaAstelle.FOMALHAUT_CONCH -> return SiaAstelle.STELLAR_FOMALHAUT
            SiaAstelle.HEXA_FOMALHAUT_CONCH -> return SiaAstelle.HEXA_FOMALHAUT /*no SP of their own: the client (0x140bd8860) reads them at Stellar Enhancement II's level*/
            SiaAstelle.EMPOWERED_RAY, SiaAstelle.ENHANCED_BOOM -> return SiaAstelle.STELLAR_ENHANCEMENT_II /*Shadow Bat's psdSkill: the bats' attacks have Shadow Bat's level*/
            NightWalker.SHADOW_BAT_ATOM, NightWalker.SHADOW_BAT_FROM_MOB_ATOM -> return NightWalker.SHADOW_BAT /*272 0x141121500: Elemental Shift upward jump reads Elemental Shift's level*/
            Noblesse.ELEMENTAL_SHIFT_HIGH -> return Noblesse.ELEMENTAL_SHIFT_FLASH
        }

        return skillId
    }
    @JvmStatic
    fun isDecentBuff(skillID: Int): Boolean {
        return isDecentAdvBlessing(skillID) || isDecentHaste(skillID) || isDecentHyperBody(skillID) || isDecentMysticDoor(skillID)
                || isDecentCombatOrders(skillID) || isDecentSharpEyes(skillID) || isDecentSpeedInfusion(skillID) || isDecentHolySymbol(skillID)
    }
    @JvmStatic
    fun isMapleWarriorSkill(skillId: Int): Boolean {
        when (skillId) {
            Hero.MAPLE_WARRIOR_HERO, Paladin.MAPLE_WARRIOR_PALADIN, DarkKnight.MAPLE_WARRIOR_DARK_KNIGHT, FirePoison.MAPLE_WARRIOR_FP, IceLightning.MAPLE_WARRIOR_IL, Bishop.MAPLE_WARRIOR_BISH, BowMaster.MAPLE_WARRIOR_BOW, Marksman.MAPLE_WARRIOR_XBOW, Pathfinder.MAPLE_WARRIOR_PF, NightLord.MAPLE_WARRIOR_NL, Shadower.MAPLE_WARRIOR_SHAD, BladeMaster.MAPLE_WARRIOR_DB, Buccaneer.MAPLE_WARRIOR_BUCC, Cannoneer.MAPLE_WARRIOR_CANNON, Jett.MAPLE_WARRIOR_JETT, Corsair.MAPLE_WARRIOR_SAIR, BlazeWizard.CALL_OF_CYGNUS_BW, DawnWarrior.CALL_OF_CYGNUS_DW, Mihile.CALL_OF_CYGNUS_MIHILE, NightWalker.CALL_OF_CYGNUS_NW, ThunderBreaker.CALL_OF_CYGNUS_TB, WindArcher.CALL_OF_CYGNUS_WA, Aran.MAPLE_WARRIOR_ARAN, Evan.MAPLE_WARRIOR_EVAN, Luminous.MAPLE_WARRIOR_LUMI, Mercedes.MAPLE_WARRIOR_MERC, Phantom.MAPLE_WARRIOR_PH, Shade.MAPLE_WARRIOR_SH, BattleMage.MAPLE_WARRIOR_BAM, Blaster.MAPLE_WARRIOR_BLASTER, Mechanic.MAPLE_WARRIOR_MECH, WildHunter.MAPLE_WARRIOR_WH, Xenon.MAPLE_WARRIOR_XENON, DemonSlayer.MAPLE_WARRIOR_DS, DemonAvenger.MAPLE_WARRIOR_DA, Hayato.AKATSUKI_WARRIOR, Kanna.AKATSUKI_HERO_KANNA, Kaiser.NOVA_WARRIOR_KAISER, Kain.NOVA_WARRIOR, Cadena.NOVA_WARRIOR_CADENA, AngelicBuster.NOVA_WARRIOR_AB, Ark.HERO_OF_THE_FLORA, Illium.HERO_OF_THE_FLORA, Adele.LEF_WARRIOR, Lara.ANIMA_WARRIOR, HoYoung.ANIMA_WARRIOR, Zero.RHINNES_PROTECTION, BeastTamer.MAPLE_GUARDIAN, Kinesis.PRESIDENTS_ORDERS -> return true /*endregion*/
        }

        return false
    }

    /** GMS skill text: "Immune to most abnormal status effects for 3 sec. after use" (Skill.wz time says 1). */
    const val HERO_WILL_IMMUNE_SECONDS: Int = 3
    @JvmStatic
    fun isHeroWillSkill(skillId: Int): Boolean {
        when (skillId) {
            Hero.HEROS_WILL_HERO, Paladin.HEROS_WILL_PALA, DarkKnight.HEROS_WILL_DRK, FirePoison.HEROS_WILL_FP, IceLightning.HEROS_WILL_IL, Bishop.HEROS_WILL_BISH, BowMaster.HEROS_WILL_BM, Marksman.HEROS_WILL_MM, Pathfinder.HEROS_WILL_PF, NightLord.HEROS_WILL_NL, Shadower.HEROS_WILL_SHAD, BladeMaster.HEROS_WILL_DB, Buccaneer.HEROS_WILL_BUCC, Cannoneer.HEROS_WILL_CANNON, Jett.HEROS_WILL_JETT, Corsair.HEROS_WILL_SAIR, 11121015, 12121015, 13121015, 14121015, 15121015, 51121015, Aran.HEROS_WILL_ARAN, Evan.HEROS_WILL_EVAN, Luminous.HEROS_WILL_LUMI, Mercedes.HEROS_WILL_MERC, Phantom.HEROS_WILL_PH, Shade.HEROS_WILL_SH, BattleMage.HEROS_WILL_BAM, Blaster.HEROS_WILL_BLASTER, Mechanic.HEROS_WILL_MECH, WildHunter.HEROS_WILL_WH, Xenon.HEROS_WILL_XENON, Lethe.DEMONS_WILL, Hayato.AKATSUKI_WILL, Kanna.BLOSSOMING_DAWN, Kaiser.NOVA_TEMPERANCE_KAISER, 61121220, Kain.NOVA_HERO_WILL, Cadena.NOVA_TEMPERANCE, AngelicBuster.NOVA_TEMPERANCE_AB, Ark.FLORAN_HEROS_WILL, Illium.FLORAN_HERO_WILL, Adele.LEF_HERO_WILL, Lara.ANIMA_HERO_WILL, HoYoung.ANIMA_HERO_WILL, BeastTamer.BEASTLY_RESOLVE, Kinesis.CLEAR_MIND -> return true /*endregion*/
        }

        return false
    }
    @JvmStatic
    fun getBindDuration(mobMaxHp: Long, totalDamage: Long, minBindDuration: Int): Int {
        // https: /*strategywiki.org/wiki/MapleStory/Formulas#Bind_Skill_Duration*/
        return minOf(minBindDuration * 2, ((minBindDuration + ((minBindDuration) * (totalDamage / (mobMaxHp)) * 1000))).toInt())
    }
    @JvmStatic
    fun isInvisible(si: SkillInfo): Boolean {
        return si.isInvisible() || INVISIBLE_SKILLS_NOT_IN_WZ.contains(si.getSkillId())
    }
    @JvmStatic
    fun getCooltimeSkillStat(skillId: Int): SkillStat {
        // Don't forget SkillConstants::getCooldownBySkillId
        return SkillStat.cooltime
    }
}
