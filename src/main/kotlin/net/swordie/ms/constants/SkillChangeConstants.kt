package net.swordie.ms.constants

import net.swordie.ms.constants.JobConstants.JobEnum

/**
 * The per-class skill changes this server carries over from the pre-v265 server, as the text the Settings window
 * shows for each job. Every flag is off by default ([PRE_PORT_CUSTOMS]): the classes then use the v265 skill data as
 * it is, and the text is empty.
 */
object SkillChangeConstants {

    // Skill changes carried over from the pre-v265 server. Off: every class uses the v265 skill data as it is.
    const val PRE_PORT_CUSTOMS: Boolean = false
    // Legion
    const val LEGION_CHANCE_HEAL_HP_SKILLID: Int = 71000211 // Aran Legion Card SkillId
    const val LEGION_CHANCE_HEAL_MP_SKILLID: Int = 71000221 // Evan Legion Card SkillId
    const val CHANCE_TO_HEAL_HP: Int = 70
    const val CHANCE_TO_HEAL_MP: Int = 70
    const val HEAL_COOLTIME: Int = 10 * 1000 // 10 seconds cooldown
    // Familiar
    const val USE_CUSTOM_EXP_REQ: Boolean = false // Using custom EXP values
    const val LV_2_EXP_REQ: Int = 2_000
    const val LV_3_EXP_REQ: Int = 10_000
    const val LV_4_EXP_REQ: Int = 20_000
    const val LV_5_EXP_REQ: Int = 25_000
    const val LV_6_EXP_REQ: Int = 80_000
    const val LV_7_EXP_REQ: Int = 140_000
    @JvmField
    val expValues: Map<Int, Int> = mapOf(
            1 to LV_2_EXP_REQ,
            2 to LV_3_EXP_REQ,
            3 to LV_4_EXP_REQ,
            4 to LV_5_EXP_REQ,
            5 to LV_6_EXP_REQ,
            6 to LV_7_EXP_REQ
    )

    @JvmStatic
    fun getSkillChangeStringByJob(jobId: Int): String {
        val job = JobConstants.JobEnum.getJobById(jobId)
        if (job == null) {
            return ""
        }
        return when (job) {
            JobEnum.FIGHTER, JobEnum.CRUSADER, JobEnum.HERO -> getHeroSkillChangeString()
            JobEnum.PAGE, JobEnum.WHITE_KNIGHT, JobEnum.PALADIN -> getPaladinSkillChangeString()
            JobEnum.SPEARMAN, JobEnum.DRAGON_KNIGHT, JobEnum.DARK_KNIGHT -> getDarkKnightSkillChangeString()
            JobEnum.FP_WIZARD, JobEnum.FP_MAGE, JobEnum.FP_ARCHMAGE -> getMageFPSkillChangeString()
            JobEnum.IL_WIZARD, JobEnum.IL_MAGE, JobEnum.IL_ARCHMAGE -> getMageILSkillChangeString()
            JobEnum.CLERIC, JobEnum.PRIEST, JobEnum.BISHOP -> getBishopSkillChangeString()
            JobEnum.HUNTER, JobEnum.RANGER, JobEnum.BOWMASTER -> getBowmasterSkillChangeString()
            JobEnum.CROSSBOWMAN, JobEnum.SNIPER, JobEnum.MARKSMAN -> getMarksmanSkillChangeString()
            JobEnum.PATHFINDER_1, JobEnum.PATHFINDER_2, JobEnum.PATHFINDER_3, JobEnum.PATHFINDER_4 -> getPathfinderSkillChangeString()
            JobEnum.ASSASSIN, JobEnum.HERMIT, JobEnum.NIGHT_LORD -> getNightLordSkillChangeString()
            JobEnum.BANDIT, JobEnum.CHIEF_BANDIT, JobEnum.SHADOWER -> getShadowerSkillChangeString()
            JobEnum.BLADE_RECRUIT, JobEnum.BLADE_ACOLYTE, JobEnum.BLADE_SPECIALIST, JobEnum.BLADE_LORD, JobEnum.BLADE_MASTER -> getDualBladeSkillChangeString()
            JobEnum.BRAWLER, JobEnum.MARAUDER, JobEnum.BUCCANEER -> getBuccaneerSkillChangeString()
            JobEnum.GUNSLINGER, JobEnum.OUTLAW, JobEnum.CORSAIR -> getCorsairSkillChangeString()
            JobEnum.PIRATE_CANNONEER, JobEnum.CANNONEER, JobEnum.CANNON_BLASTER, JobEnum.CANNON_MASTER -> getCannonMasterSkillChangeString()
            JobEnum.JETT_1, JobEnum.JETT_2, JobEnum.JETT_3, JobEnum.JETT_4 -> getJettSkillChangeString()
            JobEnum.DAWN_WARRIOR_1, JobEnum.DAWN_WARRIOR_2, JobEnum.DAWN_WARRIOR_3, JobEnum.DAWN_WARRIOR_4 -> getDawnWarriorSkillChangeString()
            JobEnum.BLAZE_WIZARD_1, JobEnum.BLAZE_WIZARD_2, JobEnum.BLAZE_WIZARD_3, JobEnum.BLAZE_WIZARD_4 -> getBlazeWizardSkillChangeString()
            JobEnum.WIND_ARCHER_1, JobEnum.WIND_ARCHER_2, JobEnum.WIND_ARCHER_3, JobEnum.WIND_ARCHER_4 -> getWindArcherSkillChangeString()
            JobEnum.NIGHT_WALKER_1, JobEnum.NIGHT_WALKER_2, JobEnum.NIGHT_WALKER_3, JobEnum.NIGHT_WALKER_4 -> getNightWalkerSkillChangeString()
            JobEnum.THUNDER_BREAKER_1, JobEnum.THUNDER_BREAKER_2, JobEnum.THUNDER_BREAKER_3, JobEnum.THUNDER_BREAKER_4 -> getThunderBreakerSkillChangeString()
            JobEnum.ARAN_1, JobEnum.ARAN_2, JobEnum.ARAN_3, JobEnum.ARAN_4 -> getAranSkillChangeString()
            JobEnum.EVAN_1, JobEnum.EVAN_2, JobEnum.EVAN_3, JobEnum.EVAN_4 -> getEvanSkillChangeString()
            JobEnum.MERCEDES, JobEnum.MERCEDES_1, JobEnum.MERCEDES_2, JobEnum.MERCEDES_3, JobEnum.MERCEDES_4 -> getMercedesSkillChangeString()
            JobEnum.PHANTOM, JobEnum.PHANTOM_1, JobEnum.PHANTOM_2, JobEnum.PHANTOM_3, JobEnum.PHANTOM_4 -> getPhantomSkillChangeString()
            JobEnum.SHADE, JobEnum.SHADE_1, JobEnum.SHADE_2, JobEnum.SHADE_3, JobEnum.SHADE_4 -> getShadeSkillChangeString()
            JobEnum.LUMINOUS, JobEnum.LUMINOUS_1, JobEnum.LUMINOUS_2, JobEnum.LUMINOUS_3, JobEnum.LUMINOUS_4 -> getLuminousSkillChangeString()
            JobEnum.DEMON_SLAYER_1, JobEnum.DEMON_SLAYER_2, JobEnum.DEMON_SLAYER_3, JobEnum.DEMON_SLAYER_4 -> getDemonSlayerSkillChangeString()
            JobEnum.DEMON_AVENGER_1, JobEnum.DEMON_AVENGER_2, JobEnum.DEMON_AVENGER_3, JobEnum.DEMON_AVENGER_4 -> getDemonAvengerSkillChangeString()
            JobEnum.BATTLE_MAGE_1, JobEnum.BATTLE_MAGE_2, JobEnum.BATTLE_MAGE_3, JobEnum.BATTLE_MAGE_4 -> getBattleMageSkillChangeString()
            JobEnum.MECHANIC_1, JobEnum.MECHANIC_2, JobEnum.MECHANIC_3, JobEnum.MECHANIC_4 -> getMechanicSkillChangeString()
            JobEnum.BLASTER_1, JobEnum.BLASTER_2, JobEnum.BLASTER_3, JobEnum.BLASTER_4 -> getBlasterSkillChangeString()
            JobEnum.XENON, JobEnum.XENON_1, JobEnum.XENON_2, JobEnum.XENON_3, JobEnum.XENON_4 -> getXenonSkillChangeString()
            JobEnum.HAYATO_1, JobEnum.HAYATO_2, JobEnum.HAYATO_3, JobEnum.HAYATO_4 -> getHayatoSkillChangeString()
            JobEnum.KANNA_1, JobEnum.KANNA_2, JobEnum.KANNA_3, JobEnum.KANNA_4 -> getKannaSkillChangeString()
            JobEnum.MIHILE_1, JobEnum.MIHILE_2, JobEnum.MIHILE_3, JobEnum.MIHILE_4 -> getMihileSkillChangeString()
            JobEnum.KAISER, JobEnum.KAISER_1, JobEnum.KAISER_2, JobEnum.KAISER_3, JobEnum.KAISER_4 -> getKaiserSkillChangeString()
            JobEnum.KAIN, JobEnum.KAIN_1, JobEnum.KAIN_2, JobEnum.KAIN_3, JobEnum.KAIN_4 -> getKainSkillChangeString()
            JobEnum.CADENA, JobEnum.CADENA_1, JobEnum.CADENA_2, JobEnum.CADENA_3, JobEnum.CADENA_4 -> getCadenaSkillChangeString()
            JobEnum.ANGELIC_BUSTER, JobEnum.ANGELIC_BUSTER_1, JobEnum.ANGELIC_BUSTER_2, JobEnum.ANGELIC_BUSTER_3, JobEnum.ANGELIC_BUSTER_4 -> getAngelicBusterSkillChangeString()
            JobEnum.ZERO, JobEnum.ZERO_1, JobEnum.ZERO_2, JobEnum.ZERO_3, JobEnum.ZERO_4 -> getZeroSkillChangeString()
            JobEnum.BEAST_TAMER, JobEnum.BEAST_TAMER_1, JobEnum.BEAST_TAMER_2, JobEnum.BEAST_TAMER_3, JobEnum.BEAST_TAMER_4 -> getBeastTamerSkillChangeString()
            JobEnum.KINESIS_0, JobEnum.KINESIS_1, JobEnum.KINESIS_2, JobEnum.KINESIS_3, JobEnum.KINESIS_4 -> getKinesisSkillChangeString()
            JobEnum.ADELE, JobEnum.ADELE_1, JobEnum.ADELE_2, JobEnum.ADELE_3, JobEnum.ADELE_4 -> getAdeleSkillChangeString()
            JobEnum.ILLIUM, JobEnum.ILLIUM_1, JobEnum.ILLIUM_2, JobEnum.ILLIUM_3, JobEnum.ILLIUM_4 -> getIlliumSkillChangeString()
            JobEnum.ARK, JobEnum.ARK_1, JobEnum.ARK_2, JobEnum.ARK_3, JobEnum.ARK_4 -> getArkSkillChangeString()
            JobEnum.HO_YOUNG, JobEnum.HO_YOUNG_1, JobEnum.HO_YOUNG_2, JobEnum.HO_YOUNG_3, JobEnum.HO_YOUNG_4 -> getHoYoungSkillChangeString()            else -> ""
        }
    }
    /**
         * Link Skills:
         *
         * Knight's Watch (Linked) has it's duration doubled. If it's Lv3 it is a permanent buff.
         *
         * Core Aura from 60 onwards. every 5 levels means +1 all stats & att/matt
         */
    const val CUSTOM_KNIGHTS_WATCH_DURATION: Boolean = PRE_PORT_CUSTOMS

    @JvmStatic
    fun GET_KNIGHTS_WATCH_CUSTOM_DURATION_MULTIPLIER(slv: Int): Int {
        if (!CUSTOM_KNIGHTS_WATCH_DURATION) {
            return 1 // no multiplier
        }
        return if (slv == 3) 0 else 2 // if Lv3  Duration=0 (Perm)  else  double duration
    }
    const val CORE_AURA_EVERY_X_LEVELS: Int = 5 // every 5 levels, increase Core Aura
    const val CORE_AURA_MINIMUM_LEVEL: Int = 70 // from 70 onwards
    const val CORE_AURA_MAXIMUM_LEVEL: Int = 220 // bonuses stop at 220

    @JvmStatic
    fun getHeroSkillChangeString(): String {
        return ""
    }
    /**
         * Paladin:
         * Light Charges (Vessel of Light) - Duration multiplied by {@value ELEMENTAL_CHARGE_DURATION_MULTI}
         * Parashock Guard - Changed to be +20% guard chance & Attack/MAttack for everyone affected by the Aura
         *
         */
    const val ELEMENTAL_CHARGE_DURATION_MULTI: Int = 5

    @JvmStatic
    fun getPaladinSkillChangeString(): String {
        return "" +
                String.format("Elemental Charge - Duration multiplied by %d.\n", ELEMENTAL_CHARGE_DURATION_MULTI) +
                String.format("Parashock Guard - Changed to be +20 percent guard chance & Attack/MAttack for everyone affected by the Aura.\n")
    }

    @JvmStatic
    fun getDarkKnightSkillChangeString(): String {
        return ""
    }
    /**
         * Mage FP:
         * Megiddo Flame's DoT can stack up to {@value MEGIDDO_FLAME_DOT_STACK} times.
         *
         */
    const val MEGIDDO_FLAME_DOT_STACK: Int = 5

    @JvmStatic
    fun getMageFPSkillChangeString(): String {
        return "" +
                String.format("Megiddo Flame's DoT can stack up to %d times.\n", MEGIDDO_FLAME_DOT_STACK)
    }
    /**
         * Mage IL:
         * Bolt Barrage - Thunder Bolts will stick to bosses (will stick to the boss with the highest HP)
         * Thunderstorm - If hitting a single target, it will proc 1 Bolt Barrage.
         * Blizzard Final Attack - 100% Chance to proc whilst Blizzard is on Cooldown.
         *
         */
    const val BOLT_BARRAGE_STICK_TO_BOSS: Boolean = PRE_PORT_CUSTOMS
    const val BOLT_BARRAGE_PROC_BY_THUNDERSTORM: Boolean = PRE_PORT_CUSTOMS
    const val BYPASS_PROC_ON_BLIZZARD_FA: Boolean = PRE_PORT_CUSTOMS

    @JvmStatic
    fun getMageILSkillChangeString(): String {
        return "" +
                String.format("%s", if (BOLT_BARRAGE_STICK_TO_BOSS) "Bolt Barrage - Thunder Bolts will stick to bosses (will stick to the boss with the highest HP).\n" else "") +
                String.format("%s", if (BOLT_BARRAGE_PROC_BY_THUNDERSTORM) "Thunderstorm - If hitting a single target, it will proc 1 Bolt Barrage.\n" else "") +
                String.format("%s", if (BYPASS_PROC_ON_BLIZZARD_FA) "Blizzard Final Attack - 100% Chance to proc whilst Blizzard is on Cooldown.\n" else "")
    }

    @JvmStatic
    fun getBishopSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getBowmasterSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getMarksmanSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getPathfinderSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getNightLordSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getShadowerSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getDualBladeSkillChangeString(): String {
        return ""
    }
    /**
         * Buccaneer:
         * Spiral Assault has no cooldown.
         *
         */
    const val SPIRAL_ASSAULT_NO_CD: Boolean = PRE_PORT_CUSTOMS

    @JvmStatic
    fun getBuccaneerSkillChangeString(): String {
        return "" +
                String.format("%s", if (SPIRAL_ASSAULT_NO_CD) "Spiral Assault - no cooldown.\n" else "")
    }
    /**
         * Corsair:
         * All Aboard - When attacking a monster, will proc Nautilus Strike
         * Broadside - When attacking a monster, will proc Ugly bomb
         * Eight-Legs Easton - Skill damage has been reduced by 33% (instead of 649% at lv30 it will be 435%). Lines increased to 8
         * Bullet Party - When activating, sacrifices all active summons to increase the duration by {@value BULLET_PARTY_DURATION_GAIN_PER_SUMMON} per active summon
         * Death Trigger - Cooldown decreased by {@value DEATH_TRIGGER_COOLDOWN_DECREASE_PER_SUMMON} seconds per active summon
         */
    const val SCURVY_SUMMON_PROC_NAUTILUS_STRIKE: Boolean = PRE_PORT_CUSTOMS
    const val BROADSIDE_PROC_UGLY_BOMB: Boolean = PRE_PORT_CUSTOMS
    const val BULLET_PARTY_SACRIFICE_SUMMONS: Boolean = PRE_PORT_CUSTOMS
    const val BULLET_PARTY_DURATION_GAIN_PER_SUMMON: Int = 2
    const val DEATH_TRIGGER_COOLDOWN_DECREASE: Boolean = PRE_PORT_CUSTOMS
    const val DEATH_TRIGGER_COOLDOWN_DECREASE_PER_SUMMON: Int = 3

    @JvmStatic
    fun getCorsairSkillChangeString(): String {
        return "" +
                String.format("%s", if (SCURVY_SUMMON_PROC_NAUTILUS_STRIKE) "All Aboard - When attacking a monster, will proc Nautilus Strike.\n" else "") +
                String.format("%s", if (BROADSIDE_PROC_UGLY_BOMB) "Broadside - When attacking a monster, will proc Ugly Bomb.\n" else "") +
                "Eight-Legs Easton - Skill damage has been reduced by 33% (instead of 649% at lv30, it will be 435%). Lines instead to 8.\n" +
                String.format("%s", if (BULLET_PARTY_SACRIFICE_SUMMONS) String.format("Bullet Party - When activating, sacrifices all active summons to increase the duration by %d seconds per active summon.\n", BULLET_PARTY_DURATION_GAIN_PER_SUMMON) else "") +
                String.format("%s", if (DEATH_TRIGGER_COOLDOWN_DECREASE) String.format("Death Trigger - Cooldown decreased by %d seconds per active summon.\n", DEATH_TRIGGER_COOLDOWN_DECREASE_PER_SUMMON) else "")
    }

    @JvmStatic
    fun getCannonMasterSkillChangeString(): String {
        return ""
    }
    /**
         * Jett:
         * Strikeforce showdown can be triggered by any skill at a {@value STRIKEFORCE_PROP_DEFAULT}% rate
         * This chance increases by {@value STRIKEFORCE_PROP_FROM_STARFALL} if Starfall is on cooldown
         * This chance increases by {@value STRIKEFORCE_PROP_FROM_SINGULARITY} if Singularity Shock is on cooldown
         *
         */
    const val STRIKEFORCE_PROC_ON_OTHER_ATTACKS: Boolean = PRE_PORT_CUSTOMS // True => Strikeforce Showdown can proc on skills other than Starforce Salvo.
    const val STRIKEFORCE_PROP_DEFAULT: Int = 1 // Default prop for Strikeforce to occur.
    const val STRIKEFORCE_PROP_FROM_STARFALL: Int = 5 // Added to prop, if Starfall is on Cooldown.
    const val STRIKEFORCE_PROP_FROM_SINGULARITY: Int = 5 // Added to prop, if Singularity Shock is on Cooldown.

    @JvmStatic
    fun getJettSkillChangeString(): String {
        return "" +
                String.format("%s", if (STRIKEFORCE_PROC_ON_OTHER_ATTACKS) String.format("Strikeforce showdown can be triggered by any skill at a %d percent chance.\n", STRIKEFORCE_PROP_DEFAULT) else "") +
                String.format("Starfall - Whilst on cooldown, increases Strikeforce proc chance by %d percent.\n", STRIKEFORCE_PROP_FROM_STARFALL) +
                String.format("Singularity - Whilst on cooldown, increases Strikeforce proc chance by %d percent.\n", STRIKEFORCE_PROP_FROM_SINGULARITY)
    }

    @JvmStatic
    fun getDawnWarriorSkillChangeString(): String {
        return ""
    }
    /**
         * Blaze Wizard
         * Orbital Flame Range - Increased the added range
         *
         */
    const val ORBITAL_FLAME_RANGE_MULTIPLIER: Double = 1.5 // Multiplier on the Added Range Hyper On/Off

    @JvmStatic
    fun getBlazeWizardSkillChangeString(): String {
        return "" +
                String.format("Orbital Flame Range - Multiplied the range by %f.\n", ORBITAL_FLAME_RANGE_MULTIPLIER)
    }
    /**
         * Wind Archer:
         * Song of Heaven - Triffling Wind will speed up the longer you hold the skill down.
         *
         */
    const val MORE_TRIFFLING_WIND_WHILE_KEYDOWN: Boolean = PRE_PORT_CUSTOMS
    const val TRIFFLING_WIND_PROC_BONUS_PER_SEC: Double = 0.8 // 0.8% increase per second
    const val TRIFFLING_WIND_PROC_BONUS_MAX: Int = 15 // 15% increase to triffling wind creation
    const val TRIFFLING_WIND_DELAY_REDUCTION_PER_SEC: Int = 8 // 8ms delay decrease per second
    const val TRIFFLING_WIND_DELAY_REDUCTION_MAX: Int = 170 // 170ms delay reduction
    const val TRIFFLING_WIND_SIMPACT_MULTIPLIER_PER_SECOND: Double = 5.0 // 1 + (1/5D) increase per second
    const val TRIFFLING_WIND_SIMPACT_MULTIPLIER_MAX: Double = 6.0 // 6x max increase
    const val TRIFFLING_WIND_KEYDOWN_GIFT_MS: Int = 2000 // 1500ms

    @JvmStatic
    fun getWindArcherSkillChangeString(): String {
        return "" +
                String.format("%s", if (MORE_TRIFFLING_WIND_WHILE_KEYDOWN) "Song of Heaven - Whilst holding the skill down. Trifling Wind becomes stronger and stronger.\n" +
                                String.format("\t- Trifling Wind Proc rate +%fpercent every second (max %d percent).\n", TRIFFLING_WIND_PROC_BONUS_PER_SEC, TRIFFLING_WIND_PROC_BONUS_MAX) +
                                String.format("\t- Trifling Wind Delay -%dms every second (max %dms).\n", TRIFFLING_WIND_DELAY_REDUCTION_PER_SEC, TRIFFLING_WIND_DELAY_REDUCTION_MAX) +
                                String.format("\t- Trifling Wind Speed +%f percent every second (max %f percent).\n", TRIFFLING_WIND_SIMPACT_MULTIPLIER_PER_SECOND, TRIFFLING_WIND_SIMPACT_MULTIPLIER_MAX) else "")
    }

    @JvmStatic
    fun getNightWalkerSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getThunderBreakerSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getAranSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getEvanSkillChangeString(): String {
        return ""
    }
    /**
         * Mercedes:
         * Spirit of Elluel
         * At the end of Spirit of Elluel,
         * the damage done to a mob by it's clones will be done again in 1 big blow (to that same mob) for {@value SPIRIT_OF_ELLUEL_HITS} hits.
         *
         */
    const val SPIRIT_OF_ELLUEL_FINISHER: Boolean = PRE_PORT_CUSTOMS
    const val SPIRIT_OF_ELLUEL_HITS: Int = 15

    @JvmStatic
    fun getMercedesSkillChangeString(): String {
        return "" +
                String.format("%s", if (SPIRIT_OF_ELLUEL_FINISHER) String.format("Spirit of Elluel - At the end, the damage done to a mob by it's clones will be done again in 1 blow for %d hits.\n", SPIRIT_OF_ELLUEL_HITS) else "")
    }

    @JvmStatic
    fun getPhantomSkillChangeString(): String {
        return "" +
                "Skill Stealing - Allow Phantom to save 1 preset. Switch between presets using Ghostwalk. (Talk to the Settings NPC)\n" +
                "Skill Stealing - Phantom can steal any non-hyper skill from Marianne in the Lumiere Ship.\n"
    }
    /**
         * Shade:
         * Spirit Bond Max (Enhanced) - Increases the recreation count of Rabbit Orb by {@value SBM_RECREATION_COUNT_INCREASE}
         * Spirit Bond Max (Enhanced) - Increased Attack Speed from +1 to +2.
         * Spirit Bond Max (Enhanced) - Increases duration to 3 minutes, but stops livers from dropping.
         *
         */
    const val SBM_RECREATION_COUNT_INCREASE: Int = 6
    const val SBM_BOOSTER: Int = -2
    const val SBM_TIME_INSTEAD_LIVER: Boolean = PRE_PORT_CUSTOMS
    const val SBM_TIME: Int = 3 * 60

    @JvmStatic
    fun getShadeSkillChangeString(): String {
        return "" +
                String.format("Spirit Bond Max (Enhanced) - Increases the recreation count of Rabbit Orb by %d.\n", SBM_RECREATION_COUNT_INCREASE) +
                String.format("Spirit Bond Max (Enhanced) - Increased Attack Speed from 1 to %d.\n", -SBM_BOOSTER) +
                String.format("Spirit Bond Max (Enhanced) - Increases duration to %d seconds, but won't drop livers.\n", SBM_TIME)
    }
    /**
         * Luminous:
         * Light Speed - Greatly increased teleport range.
         * Equilibrium - Gives 3 attack speed
         * Equilibrium - During Equilibrium, channel your roots with the Black Mage. Whilst attacking summon chains from the ground to attack nearby mobs.
         * Baptism of Light and Darkness - When the Counter 12 is reached. A buff 'Overcoming Terror' is given.
         * Overcoming Terror - Gives 1 attack speed. Also allows more chains to be summoned whilst in Equilibrium.
         *
         */
    const val EQUILIBRIUM_BOOSTER: Int = -3
    const val TERROR_BOOSTER: Int = -1
    const val TERROR_DURATION: Int = 10
    const val TERROR_MOONLIGHT_SPEAR_CD: Int = 200
    const val NORMAL_MOONLIGHT_SPEAR_CD: Int = 600

    @JvmStatic
    fun getLuminousSkillChangeString(): String {
        return "" +
                "Light Speed - Greatly increased the Teleport range.\n" +
                String.format("Equilibrium - Gives %d attack speed.\n", -EQUILIBRIUM_BOOSTER) +
                "Equilibrium - During Equilibrium, channel your roots with the Black Mage. Summon dark chains from the ground to attack nearby mobs.\n" +
                "Baptism of Light and Darkness - When the Counter reaches 12. A buff 'Overcoming Terror' is given.\n" +
                String.format("Overcoming Terror - Gives %d Attack. Also allows more chains to be summoned whilst in Equilibrium.\n", -TERROR_BOOSTER)
    }

    @JvmStatic
    fun getDemonSlayerSkillChangeString(): String {
        return ""
    }
    /**
         * Demon Avenger:
         * Execution (Purple) - Creates 1 Nether Shield per Mob hit (at {@value NETHER_SHIELD_BY_EXECUTION_CHANCE}) and recreates {@value NETHER_SHIELD_BY_EXECUTION_RECREATIONS} times.
         *
         */
    const val DEMONIC_FRENZY_HEAL_CAP: Boolean = PRE_PORT_CUSTOMS
    const val DEMONIC_FRENZY_HEAL_CAP_VALUE: Int = 2
    const val NETHER_SHIELD_BY_EXECUTION_CHANCE: Int = 40
    const val NETHER_SHIELD_BY_EXECUTION_RECREATIONS: Int = 4

    @JvmStatic
    fun getDemonAvengerSkillChangeString(): String {
        return String.format("%s", if (DEMONIC_FRENZY_HEAL_CAP) String.format("Increased Demonic Frenzy Healing Limit to %d percent.\n", DEMONIC_FRENZY_HEAL_CAP_VALUE) else "") +
                String.format("Execution (Purple) - Creates 1 Nether Shield per Mob hit, at a %d percent chance. Nether Shields created from Execution will recreate %d times.\n", NETHER_SHIELD_BY_EXECUTION_CHANCE, NETHER_SHIELD_BY_EXECUTION_RECREATIONS)
    }
    /**
         * Battle Mage:
         * Auras are stackable (including Aura Scythe)
         *
         */
    const val STACKING_AURAS: Boolean = PRE_PORT_CUSTOMS

    @JvmStatic
    fun getBattleMageSkillChangeString(): String {
        return "" +
                String.format("%s", if (STACKING_AURAS) "Auras are stackable (including Aura Scythe).\n" else "")
    }

    @JvmStatic
    fun getMechanicSkillChangeString(): String {
        return ""
    }
    /**
         * Xenon:
         * Amaranth Generator whilst active:
         * Pinpoint salvo will have a cooldown of {@value PINPOINT_SALVO_CD_WHILST_AMARANTH} milliseconds.
         *
         */
    const val AMARANTH_LOWER_ROCKETS_CD: Boolean = PRE_PORT_CUSTOMS
    const val PINPOINT_SALVO_CD_WHILST_AMARANTH: Int = 200

    @JvmStatic
    fun getXenonSkillChangeString(): String {
        return "" +
                String.format("%s", if (AMARANTH_LOWER_ROCKETS_CD) String.format("Amaranth Generator - whilst active, Pinpoint salvo has a cooldown of %d ms.\n", PINPOINT_SALVO_CD_WHILST_AMARANTH) else "")
    }

    @JvmStatic
    fun getBlasterSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getHayatoSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getKannaSkillChangeString(): String {
        return ""
    }

    @JvmStatic
    fun getMihileSkillChangeString(): String {
        return ""
    }
    /**
         * Kaiser:
         * Dragon Link: Bonus Gauge is {@value DRAGON_LINK_BONUS_GAUGE}
         * Tempest Blade: Kaiser can also control blades above non-kaiser party members, within range.
         *
         */
    const val DRAGON_LINK_BONUS_GAUGE: Int = 25 // Added Gauge using DragonLink
    const val TEMPEST_BLADE_ON_PARTY_MEMBERS: Boolean = PRE_PORT_CUSTOMS // Allows Tempest Blades to be activated on party members to be commanded by kaiser
    const val TEMPEST_BLADE_ON_PARTY_MEMBER_DURATION: Int = 180 // 180 seconds duration
    const val TEMPEST_BLADE_DAMR: Int = 10 // 10% DamR
    const val TEMPEST_BLADE_DAMR_PER_PARTY_MEMBER: Int = 5 // 20% DamR

    @JvmStatic
    fun getKaiserSkillChangeString(): String {
        return "" +
                String.format("Dragon Link - Added Bonus Gauge is %d.\n", DRAGON_LINK_BONUS_GAUGE) +
                String.format("Tempest Blade - Kaiser can control blades above non-kaiser party members, within a certain range.\n")
    }

    @JvmStatic
    fun getKainSkillChangeString(): String {
        return ""
    }
    /**
         * Cadena:
         *
         */
    const val VOID_STRIKE_CD_CHANGE: Boolean = PRE_PORT_CUSTOMS
    const val VOID_STRIKE_CD_REDUCTION: Int = 400 // ms

    @JvmStatic
    fun getCadenaSkillChangeString(): String {
        return ""
    }
    /**
         * Angelic Buster
         * Soul Buster can trigger soul seeker expert
         *
         */
    const val SOUL_BUSTER_PROC_SOUL_SEEKER_EXPERT: Boolean = PRE_PORT_CUSTOMS // Soul Buster can proc Soul Seeker Expert

    @JvmStatic
    fun getAngelicBusterSkillChangeString(): String {
        return "" +
                String.format("%s", if (SOUL_BUSTER_PROC_SOUL_SEEKER_EXPERT) "Soul Buster - can trigger Soul Seeker Expert.\n" else "")
    }
    /**
         * Zero:
         * Advanced Earth Break & Wind Break Shockwaves - duration multiplied by  {@value ADVANCED_TILES_DURATION_MULTIPLIER}.
         * DoubleTime - Doesn't require you to hit mobs to increase in stack.
         * Divine Speed - Attack Speed {@value DIVINE_SPEED_BOOSTER_VALUE}.
         *
         *
         *
         * Rising Slash - damage has been decreased from 680% to 230%, number of hits has been increased from 2 to 6
         * Air Raid - Advanced Power Stomp and the shockwave’s damage has been decreased from 980% to 330%, number of hits has been increased from 3 to 9
         * Moon Strike - damage has been decreased from 180% to 120%, number of hits has been increased from 4 to 6
         * Pierce Thrust - damage has been decreased from 250% to 170%, number of hits has been increased from 4 to 6
         * Shadow Strike - damage has been decreased from 310% to 195%, number of hits has been increased from 5 to 8
         * Flash Cut - damage has been decreased from 610% to 205%, number of hits has been increased from 2 to 6
         * Flash Assaulter - damage has been decreased from 330% to 165%, number of hits has been increased from 4 to 8
         * Spin Cutter - damage has been decreased from 355% to 180%, number of hits has been increased from 4 to 8
         * Advanced Spin Cutter - damage has been decreased from 520% to 260%, number of hits has been increased from 5 to 10, sword afterimage’s damage has been decreased from 520% to 130%, number of hits has been increased from 1 to 4
         * Spin Drive - damage has been decreased from 780% to 260%, number of hits has been increased from 2 to 6
         * Wheel Wind - damage has been decreased from 220% to 120%, number of hits has been increased from 1 to 2
         *
         * Advanced Wheel Wind - damage has been decreased from 400% to 200%, number of hits has been increased from 1 to 2
         * Rolling Cross - damage has been decreased from 365% to 215%, number of hits has been increased from 7 to 12
         * Advanced Rolling Cross - damage has been decreased from 530% to 365%, number of hits has been increased from 8 to 12, sword afterimage’s damage has been decreased from 700% to 350%, number of hits has been increased from 1 to 2
         * Rolling Assault - damage has been decreased from 550% to 275%, number of hits has been increased from 5 to 10
         * Advanced Rolling Assault - damage has been decreased from 745% to 375%, number of hits has been increased from 6 to 12, sword afterimage’s damage has been decreased from 745% to 250%, number of hits has been increased from 1 to 3
         * Giga Crash - damage has been decreased from 750% to 250%, number of hits has been increased from 2 to 6
         *
         * Falling Star - damage has been decreased from 670% to 225%, number of hits has been increased from 2 to 6, shockwave’s damage has been decreased from 670% to 225%, number of hits has been increased from 1 to 3
         * Earth Break - damage has been decreased from 515% to 260%, number of hits has been increased from 4 to 8, shockwave’s damage has been decreased from 515% to 260%, number of hits has been increased from 4 to 8
         * Advanced Earth Break - damage has been decreased from 760% to 380%, number of hits has been increased from 5 to 10, shockwave’s damage has been decreased from 570% to 285%, number of hits has been increased from 5 to 10
         * Wind Cutter - damage has been decreased from 325% to 165%, number of hits has been increased from 4 to 8, whirlwinds’ damage has been decreased from 325% to 110%, number of hits has been increased from 1 to 3
         * Wind Striker - damage has been decreased from 500% to 250%, number of hits has been increased from 4 to 8
         * Storm Break - damage has been decreased from 430% to 215%, number of hits has been increased from 4 to 8, whirlwinds’ damage has been decreased from 430% to 215%, number of hits has been increased from 2 to 4
         * Advanced Storm Break - damage has been decreased from 670% to 335%, number of hits has been increased from 5 to 10, whirlwinds’ damage has been decreased from 670% to 335%, number of hits has been increased from 2 to 4
         */
    const val ADVANCED_TILES_DURATION_MULTIPLIER: Int = 2 // Advanced Wind Breaker and Earth Break Duration Multiplier
    const val DOUBLE_TIME_COUNTER_REQUIRES_MOB_HITS: Boolean = false // Double time stack needs mobs to be hit to increase

    @JvmStatic
    fun getZeroSkillChangeString(): String {
        return "" +
                String.format("Advanced Earth Break & Wind Break Shockwaves - duration multiplied by %d,\n", ADVANCED_TILES_DURATION_MULTIPLIER) +
                String.format("%s", if (DOUBLE_TIME_COUNTER_REQUIRES_MOB_HITS) String.format("Double Time - Does not require you to hit mobs to increase stack.\n") else "")
    }

    @JvmStatic
    fun getBeastTamerSkillChangeString(): String {
        return "" +
                "Critter Select - No Action Delay"
    }
    /**
         * Kinesis:
         * Psychic Drain - Cooldown reduced to 1 second.
         * Kinetic Jaunt - Cooldown reduced to 5 second.
         * Mind Break - Cooldown reduced to 10 second.
         * Mind Break - Final Damage per mob tripled.
         * Mind Break - If current Mind Break buff is better than the one that would be given. Pick the most beneficial one.
         * Ultimate BPM - Stops consuming PP after 800ms of not hitting mobs.
         */
    const val PSYCHIC_DRAIN_REDUCE_CD: Boolean = PRE_PORT_CUSTOMS
    const val PSYCHIC_DRAIN_COOLDOWN: Int = 1 // 1sec
    const val KINETIC_JAUNT_REDUCE_CD: Boolean = PRE_PORT_CUSTOMS
    const val KINETIC_JAUNT_COOLDOWN: Int = 5 // 5sec
    const val MIND_BREAK_REDUCE_CD: Boolean = PRE_PORT_CUSTOMS
    const val MIND_BREAK_COOLDOWN: Int = 10 // 10sec
    const val MIND_BREAK_FD_BUFF: Boolean = PRE_PORT_CUSTOMS
    const val MIND_BREAK_FD_MULTIPLIER: Int = 3
    const val MIND_BREAK_MOST_BENEFICIAL_BUFF: Boolean = PRE_PORT_CUSTOMS // Grabs best buff from Mind Break. current one or the new one
    const val BPM_NO_COST_NOT_HITTING_MOBS: Boolean = PRE_PORT_CUSTOMS
    const val BPM_NO_COST_AFTER_MS: Int = 800 // 0.8sec

    @JvmStatic
    fun getKinesisSkillChangeString(): String {
        return String.format("%s", if (PSYCHIC_DRAIN_REDUCE_CD) String.format("Psychic Drain - Cooldown reduced to %d second(s).\n", PSYCHIC_DRAIN_COOLDOWN) else "") +
                String.format("%s", if (KINETIC_JAUNT_REDUCE_CD) String.format("Kinetic Jaunt - Cooldown reduced to %d second(s).\n", KINETIC_JAUNT_COOLDOWN) else "") +
                String.format("%s", if (MIND_BREAK_REDUCE_CD) String.format("Mind Break - Cooldown reduced to %d second(s).\n", MIND_BREAK_COOLDOWN) else "") +
                String.format("%s", if (MIND_BREAK_FD_BUFF) String.format("Mind Break - Final Damage bonus per mob, multiplied by %d.\n", MIND_BREAK_FD_MULTIPLIER) else "") +
                String.format("%s", if (MIND_BREAK_MOST_BENEFICIAL_BUFF) String.format("Mind Break - Auto picks most beneficial buff.\n") else "") +
                String.format("%s", if (BPM_NO_COST_NOT_HITTING_MOBS) String.format("Ultimate BPM - Stops consuming PP after %dms of not hitting mobs.\n", BPM_NO_COST_AFTER_MS) else "")
    }
    /**
         * Adele:
         * Hunting Decree - Affected by Buff Duration up to {@value HUNTING_DECREE_DURATION_CAP} ms.
         *
         */
    const val HUNTING_DECREE_AFFECTED_BY_BUFF_DURATION: Boolean = PRE_PORT_CUSTOMS // Ether Swords duration will be affected by Buff Duration
    const val HUNTING_DECREE_DURATION_CAP: Int = 45000 // Max Duration

    @JvmStatic
    fun getAdeleSkillChangeString(): String {
        return "" +
                String.format("%s", if (HUNTING_DECREE_AFFECTED_BY_BUFF_DURATION) String.format("Hunting Decree - Affected by Buff Duration up to %d ms.\n", HUNTING_DECREE_DURATION_CAP) else "")
    }
    /**
         * Illium:
         * Complete overhaul of the 'gauge system'. Instead of only requiring to have X crystal gauge. It will now also consume them. And you do not need to reset your Crystal Battery
         *
         * Longinus Zone - Reacts with any Crystal, only if the crystal is inside the Longinus Zone. Reacts upon Creation and Removal.
         * Templar Knight - Reacts with any Crystal, only if the crystal is touched by the Energy Strike of Templar Knight.
         *
         */
    const val CUSTOM_GAUGE_SYSTEM: Boolean = false // Changes gauge system to consume crystal gauge when using skills that require it
    const val VORTEX_WINGS_USAGES: Int = 3 // Increases the amount of Vortex Wings that can be used whilst in Wings Of Glory mode.
    const val DECREASE_LONGINUS_SPEAR_CD: Boolean = PRE_PORT_CUSTOMS // Every {DEC_LONGINUS_GAUGE_COUNT} summon gauge obtained, it will decrease longinus spear by 1sec
    const val DEC_LONGINUS_GAUGE_COUNT: Int = 10
    const val REACT_ON_LONGINUS_ZONE: Boolean = PRE_PORT_CUSTOMS // If Crystal is inside Longinus Zone on use. React
    const val REACT_ON_LONGINUS_ZONE_INCREASE: Int = 8 // Increase Crystal Gauge by 8
    const val REACT_ON_TEMPLAR_KNIGHT: Boolean = PRE_PORT_CUSTOMS // If Crystal is hit by Templar Knight's Shoot Object. React
    const val REACT_ON_TEMPLAR_KNIGHT_INCREASE: Int = 2 // Increase Crystal Gauge by 2

    @JvmStatic
    fun getIlliumSkillChangeString(): String {
        return "" +
                String.format("Vortex Wings - Can use Vortex Wing %d times during Wings of Glory.\n", VORTEX_WINGS_USAGES) +
                String.format("%s", if (DECREASE_LONGINUS_SPEAR_CD) String.format("Every %d summon gauge obtained, will decrease Longinus Spear cooldown by 1 sec.\n", DEC_LONGINUS_GAUGE_COUNT) else "") +
                String.format("%s", if (REACT_ON_LONGINUS_ZONE) String.format("Longinus Zone - Reacts with any Crystal, within the Zone. Reaction is triggered upon Zone Creation and Zone Removal. Increases Gauge by %d. (Reaction cooldown is not triggered).\n", REACT_ON_LONGINUS_ZONE_INCREASE) else "") +
                String.format("%s", if (REACT_ON_TEMPLAR_KNIGHT) String.format("Templar Knight - Reacts with any Crystal, hit by its Energy Strike. Increases Gauge by %d. (Reaction cooldown is not triggered).\n", REACT_ON_TEMPLAR_KNIGHT_INCREASE) else "")
    }

    @JvmStatic
    fun getArkSkillChangeString(): String {
        return ""
    }
    /**
         * HoYoung:
         * Gold-Banded Cudgel - Final Blow gives {@value CUDGEL_FINAL_DAMAGE_VALUE}% final damage for {@value CUDGEL_FINAL_DAMAGE_DURATION} seconds.
         * Sage: Tai Yu Miracle Tonic - Whilst active allows HoYoung to create an additional {@value MASTER_ELIXIR_ADDED_CLONE_COUNT} clones.
         *
         */
    const val CUDGEL_FINAL_DAMAGE_VALUE: Int = 20 // 20% FD
    const val CUDGEL_FINAL_DAMAGE_DURATION: Int = 10 // seconds
    const val MASTER_ELIXIR_ADDED_CLONE_COUNT: Int = 6

    @JvmStatic
    fun getHoYoungSkillChangeString(): String {
        return "" +
                String.format("Gold-Banded Cudgel - Final Blow gives %d percent final damage for %d seconds.\n", CUDGEL_FINAL_DAMAGE_VALUE, CUDGEL_FINAL_DAMAGE_DURATION) +
                String.format("Sage: Tai Yu Miracle Tonic - Whilst active allows HoYoung to create an additional %d clones.\n", MASTER_ELIXIR_ADDED_CLONE_COUNT)
    }
}
