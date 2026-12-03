package net.swordie.ms.constants

/** The quest ids the server reads for a feature, outside the quest data itself. */
object QuestConstants {


    const val QUEST_ALERT: Int = 1099
    const val QUEST_NAVIGATION: Int = 1951
    const val RUNE_STATE: Int = 1903
    const val RUNE_COUNT: Int = 500321
    const val DEATH_INFO: Int = 100716 // decDropR=X;decExpR=Y;

    const val WILD_HUNTER_JAGUAR_STORAGE_ID: Int = 23008
    const val WILD_HUNTER_JAGUAR_CHOSEN_ID: Int = 23009
    const val FIFTH_JOB_QUEST: Int = 1465
    const val A_DIVINE_POWER: Int = 1484 // for auth symbols
    const val NODESHARD_COUNT: Int = 1477
    const val DIMENSION_LIBRARY: Int = 32600
    const val SKILL_COMMAND_LOCK_QUEST_ID_2: Int = 1544
    const val SKILL_COMMAND_LOCK_QUEST_ID: Int = 21770
    const val HO_YOUNG_SHAPESHIFT_QUEST_ID: Int = 7786
    const val DAMAGE_SKIN: Int = 7291
    const val TOWER_CHAIR: Int = 7266
    // game settings window (USER_QUICK_SLOT_MODIFIED), quest-ex records as in the reference server
    const val GAME_SETTING_1: Int = 368
    const val GAME_SETTING_2: Int = 369
    const val GAME_SETTING_3: Int = 370
    const val OVERAL_SETTING: Int = 101563
    const val OVERAL_SETTING_DEFAULT: String = "acpHP=0;alFol=1;chAl=1;alAl=1;alPa=1;alExch=1;alHome=1;soErUI=0;alMe=1;bufFav=0;chFr=1;alFr=1;bufAual=1;alMapT=1;chGu=1;frOnNot=1;flHP=19;alGu=1;bufMin=0;soulUI=1;alWh=1;flMP=19;debufMin=0"
    const val QUICK_SLOT_SETTING: Int = 101790
    const val QUICK_SLOT_SETTING_DEFAULT: String = "qsLock=0;qsLeft=1;petHP=50;qsCol=16;petMP=50;qsMin=0;qmMin=0"
    const val SOUL_EFFECT: Int = 26535 // effect=X  |  X = 0 or 1
    const val TITLE_MEDAL_SHOW: Int = 101149 // 1007=medal on/off; 1009=title on/off

    // [Custom] Screen Effects (Like Kaiser Flame effect or Luminous Chain effect)
    const val SW_CUSTOM_EFFECT: Int = 999_999 // NoEffect=1 -> disabled | anything else -> enabled
    const val SW_PHANTOM_LOADOUT_PRESET: Int = 999_998 // NoEffect=1 -> disabled | anything else -> enabled
    const val SW_DEMON_SLAYER_DF_ORBS: Int = 999_997 // NoEffect=1 -> disabled | anything else -> enabled

    // Dojo
    const val DOJO_FLOOR_REACHED: Int = 100466 // Floor=X

    //Daily Quests
    const val VANISHING_JOURNEY_WEEKLY_AMOUNT: Int = 8
    const val VANISHING_JOURNEY_COUNT_QUEST: Int = 34127 //count=x
    const val VANISHING_JOURNEY_DAILY_QUEST: Int = 34129

    const val CHU_CHU_WEEKLY_AMOUNT: Int = 8
    const val CHU_CHU_COUNT_QUEST: Int = 39016 //count=x
    const val CHU_CHU_DAILY_QUEST: Int = 39014

    const val LACHELEIN_WEEKLY_AMOUNT: Int = 8
    const val LACHELEIN_COUNT_QUEST: Int = 34380 //count=x
    const val LACHELEIN_DAILY_QUEST: Int = 34378

    const val ARCANA_WEEKLY_AMOUNT: Int = 8
    const val ARCANA_COUNT_QUEST: Int = 39037 //count=x
    const val ARCANA_DAILY_QUEST: Int = 39035

    const val MORASS_WEEKLY_AMOUNT: Int = 8
    const val MORASS_COUNT_QUEST: Int = 34298 //count=x
    const val MORASS_DAILY_QUEST: Int = 34275

    const val ESFERA_WEEKLY_AMOUNT: Int = 8
    const val ESFERA_COUNT_QUEST: Int = 34775 //count=x
    const val ESFERA_DAILY_QUEST: Int = 34773

    // v265 region dailies (Vanishing Journey 38450 .. Limina 38476): picked up again every day
    const val REGION_DAILY_QUEST_FIRST: Int = 38450
    const val REGION_DAILY_QUEST_LAST: Int = 38476
    // Grandis dailies (Cernium 19020 .. Geardock 19048 in v271, each a start quest and three tiers)
    const val GRANDIS_DAILY_QUEST_FIRST: Int = 19020
    const val GRANDIS_DAILY_QUEST_LAST: Int = 19051

    const val CERNIUM_WEEKLY_AMOUNT: Int = 8
    const val CERNIUM_DAILY_QUEST: Int = 39819

    const val HOTEL_ARCUS_WEEKLY_AMOUNT: Int = 6
    const val HOTEL_ARCUS_DAILY_QUEST: Int = 38150




    // Shade
    const val SPIRIT_BOND_MAX_QUEST_ID: Int = 1542

    // Mechanic
    const val MECH_SUIT_COLOUR: Int = 7825 // hue=X

    // Kaiser
    const val KAISER_MORPH_COLOUR: Int = 12860 // inner=X;extern=Y;premium=Z;

    // Zero
    const val ZERO_LAST_QUEST: Int = 40914 // required to be able to start other quests
    const val ZERO_WEAPON_GRADE: Int = 41901 // grade=X;broken=Y  |  Y = 0 or 1
    const val LAPIS_LAZULI: Int = 40905 // Allows for opening the ZeroWeaponUI
    const val EGO_EQUIP_TALK_REQUEST: Int = 40902 // number=X

    // Union
    const val UNION_START_QUEST: Int = 16013
    const val UNION_MAP: Int = 1601400 // qrKey 16014
    const val UNION_COIN: Int = 500629 // lastTime=220422040404;point=x
    const val UNION_RANK: Int = 18771 // rank=XXX (101 is default, check Etc.wz/mapleUnion/unionRank. 1st digit is top node, 3rd is child node, 2nd digit always seems to be empty.
    const val UNION_RAID_COIN: Int = 18098 // lastTime=YYMMDDHHMMSS;coin=x (unclaimed raid coins; client 0x1444a3fe0, 0x142e504b0)
    const val UNION_RAID: Int = 18790 // mod=x;lastTime=YYMMDDHHMMSS;damage=x;coin=x idk what mob is
    const val UNION_RAID_BOSS: Int = 18792 // mobDefenceHP=X;mobType=Y;mobNormalHP=Z;
    const val UNION_QUEST: Int = 18793 // q0=0;q1=0;pq=0;q2=0;q1Date=YY/MM/DD;pqDate=YY/MM/DD;q2Date=YY/MM/DD
    const val UNION_SYNERGY_BOARD: Int = 18791 // X=Y; repeated 8 times, 0 <= x & y <= 7
    const val UNION_PRESET: Int = 500630 // presetNo=n, 0~4
    /** [Legion] Champion's Path: GMS sends it completed with the same time on every character of the account. */
    const val UNION_CHAMPION_PATH: Int = 504775
    /** The Mover's World Leap attempts: ring2025=1;leapTryTime=yyMMddHHmmssSSS (UTC), quest-ex only. */
    const val WORLD_LEAP_TRY: Int = 100635
    /** Records GMS sends only as quest-ex (MESSAGE 13 and the login quest-ex list), never as started quests. */
    const val WHIP_THE_WHELPS: Int = 16011
    const val DEFEAT_GOLDEN_WYVERN: Int = 16012

    // Dailies
    const val DAILIES_QUEST: Int = 9_999_998 // DailyTypeVal=LastUpdate

    /** The Ring of Samsara pick Power of Destiny casts: "date=yyyyMMdd;id=<400001093..096>" (272 login quest-ex). */
    const val POWER_OF_DESTINY_PICK: Int = 66948
    const val POWER_OF_DESTINY_PICK_KEY: String = "id"

    //Power Crystal
    const val POWER_CRYSTAL_QUEST: Int = 501619 // client reads count/max here (0x140c56b30), not 66449
    const val POWER_CRYSTAL_CHAR_QUEST: Int = 101990 // character row max (0x140c56bf0)
    const val POWER_CRYSTAL_WEEKLY_COUNT: Int = 180



    // Mini-Games
    const val CASTLE_COLUMN_QUEST: Int = 16209 // Point=X;Score=Y


    // Silent Crusade
    const val SILENT_CRUSADE_WANTED_TAB_1: Int = 1648
    const val SILENT_CRUSADE_WANTED_TAB_2: Int = 1649
    const val SILENT_CRUSADE_WANTED_TAB_3: Int = 1650
    const val SILENT_CRUSADE_WANTED_TAB_4: Int = 1651

    const val MEDAL_REISSUE_QUEST: Int = 29949
    const val CASH_SHOP_TUTORIAL: Int = 61646
    /** Cash outfit presets: preset0-2 (page order), applied_new, preset_new, click, preset (the applied page). */
    const val CASH_OUTFIT_PRESETS: Int = 27043

    // Voyage
    const val VOYAGE_PRE_QUEST: Int = 17614
    const val VOYAGES: Int = 17018 // 0=X;1=Y;2=Z; | where key is routeId
    const val VOYAGES_TOTAL: Int = 17932 // Near=X | where X is the total amount of voyages done.

    // Familiar
    const val FAMILIAR_POINTS: Int = 65427 // point=x
    const val FAMILIAR_SLOT1: Int = 65456 // slotX=1  |  famimax=1
    const val FAMILIAR_SLOT2: Int = 64996

    // Tower Of Oz
    const val TOWER_OF_OZ_PILL_SLOT: Int = 42000 // slot1=1;slot2=0;slot3=-1  | 1=filled, -1=locked 0=empty
    const val TOWER_OF_OZ_DAILY_CLEARS: Int = 42001 // tc=TODAY_CLEARS;c=MAX_CLEARS(200);d=DATE(YY/MM/DD);
    const val TOWER_OF_OZ_REWARD: Int = 42002 // reward=1;Scr=0;f=0;t=99999999
    const val OZ_POINTS: Int = 42003 // point=X
    const val TOWER_OF_OZ_TIMER: Int = 42011 // time=MS;type=1
    const val TOWER_OF_OZ_MISSED_SHOTS: Int = 42103 // missShot=N, the 14F FPS room's misses
    const val TOWER_OF_OZ_TIMER_START: Int = 42012 // timeAtStart=SECONDS
    const val TOWER_OF_OZ_CLEAR_INFO_1: Int = 42017 // 1=0 ~ 10=0 | Floors that are cleared. 0=not, 1=cleared
    const val TOWER_OF_OZ_CLEAR_INFO_2: Int = 42018 // 11=0 ~ 20=0 | Floors that are cleared. 0=not, 1=cleared
    const val TOWER_OF_OZ_CLEAR_INFO_3: Int = 42019 // 21=0 ~ 30=0 | Floors that are cleared. 0=not, 1=cleared
    const val TOWER_OF_OZ_CLEAR_INFO_4: Int = 42020 // 40=0;31=0;32=0;33=0;34=0;35=0;36=0;37=0;38=0;39=0;24_Q1=0;24_Q2=0;24_Q3=0;24_Q4=0
    const val TOWER_OF_OZ_CLEAR_INFO_5: Int = 42021 // 41=0 ~ 50=0 | Floors that are cleared. 0=not, 1=cleared
    const val TOWER_OF_OZ_FLOOR_TIMER: Int = 42029 // type=1;time=MS | 10000000 at a floor's start, 0 at its end
    const val TOWER_OF_OZ_FLOOR_KILLS: Int = 42101 // kc=0;isClear=0;kc2=0;kc3=0;kc4=0;dt=yy/MM/dd/HH/mm | the floor's kills

    const val TOWER_OF_OZ_TIME_INFO: Int = 42109 // ht=120;rt=720

    // World Map Bookmark
    const val WORLD_MAP_BOOKMARK_1_14: Int = 7697 // idx=fieldId {0~14}
    const val WORLD_MAP_BOOKMARK_15_29: Int = 7698 // idx=fieldId {15-29}

    // Surprise Mission
    const val SURPRISE_MISSION_QUEST_ID: Int = 49000 // count=0;Quest=49013;day=153795;QET=20220129091858;state=1

    // Custom Title
    /** Where titles were kept before ACTIVE_TITLE_RECORD (property nickItem); read only when that record is absent. */
    const val ACTIVE_TITLE_QUEST_ID: Int = 9_999_999
    /** The worn title's item id, as GMS keeps it; the client re-applies it from this record on field entry (0x1453ae050). */
    const val ACTIVE_TITLE_RECORD: Int = 7290
    const val CUSTOM_TITLE_QUEST_ID: Int = 65503 // Look=3700625;expire=:000;Stat=3700625;date=:855;Title=MVP Red

    // Boss prequests
    // TODO: Lotus/Damien quests
    const val PREQ_URSUS: Int = 33565
    const val PREQ_EASY_MAGNUS: Int = 31851
    const val PREQ_MAGNUS: Int = 31833
    const val PREQ_MAGNUS_HELISEUM: Int = 38858 // [Heliseum] The Final Battle, v265's Magnus prequest
    const val PREQ_OMNI_CLN: Int = 3496
    const val PREQ_PAPULATUS: Int = 3470
    const val PREQ_CRA: Int = 30007
    const val PREQ_VON_LON_1: Int = 1562 // [Lion King's Castle] A Frozen Heart
    const val PREQ_VON_LON_2: Int = 3170
    const val PREQ_HORNTAIL: Int = 7313
    const val PREQ_ARKARIUM: Int = 31179
    const val PREQ_PINK_BEAN: Int = 3521
    const val PREQ_CYGNUS: Int = 31152
    const val PREQ_LUCID: Int = 34330 //Don't add this to account quests since it's part of lachelein questline
    const val PREQ_GOLLUX: Int = 17523
    const val PREQ_GLOOM: Int = 35632
    const val PREQ_VERUS_HILLA: Int = 36772
    const val PREQ_DARKNELL: Int = 35815
    const val PREQ_BLACK_MAGE: Int = 35815
    const val PREQ_RANMARU: Int = 58913
    const val PREQ_WILL: Int = 37871 //Don't add this to account quests since it's part of esfera questline
    const val PREQ_JULIETA_1: Int = 64142
    const val PREQ_JULIETA_2: Int = 64208

    @JvmField
    val ACCOUNT_WIDE_QUESTS: Set<Int> = setOf(
        // TODO: Lotus/Damien quests
        PREQ_URSUS,
        PREQ_EASY_MAGNUS,
        PREQ_MAGNUS,
        PREQ_MAGNUS_HELISEUM,
        PREQ_OMNI_CLN,
        PREQ_PAPULATUS,
        PREQ_CRA,
        PREQ_VON_LON_1,
        PREQ_VON_LON_2,
        PREQ_HORNTAIL,
        PREQ_ARKARIUM,
        PREQ_PINK_BEAN,
        PREQ_CYGNUS,
        PREQ_LUCID,
        PREQ_GOLLUX,
        PREQ_GLOOM,
        PREQ_VERUS_HILLA,
        PREQ_BLACK_MAGE, //  PREQ_DARKNELL same id,
        PREQ_RANMARU,
        PREQ_JULIETA_1,
        PREQ_JULIETA_2,
        UNION_START_QUEST,
        UNION_CHAMPION_PATH,
        UNION_COIN,
        UNION_RAID,
        UNION_RAID_COIN,
        UNION_RAID_BOSS,
        WHIP_THE_WHELPS,
        DEFEAT_GOLDEN_WYVERN,
        POWER_CRYSTAL_QUEST,
        VANISHING_JOURNEY_DAILY_QUEST,
        CHU_CHU_DAILY_QUEST,
        LACHELEIN_DAILY_QUEST,
        ARCANA_DAILY_QUEST,
        MORASS_DAILY_QUEST,
        ESFERA_DAILY_QUEST,
        CERNIUM_DAILY_QUEST,
        HOTEL_ARCUS_DAILY_QUEST
    )

    @JvmField
    val VANISHING_JOURNEY_QUESTS: Set<Int> = setOf(
        QuestConstants.VANISHING_JOURNEY_DAILY_QUEST,
        34130,
        34131,
        34132,
        34133,
        34134,
        34135,
        34136,
        34137,
        34138,
        34139,
        34140,
        34141,
        34142,
        34143,
        34144,
        34145,
        34146,
        34147,
        34148,
        34149,
        34150,
        // also given by Rona (Quest.wz area 207), not in the parent quest's pool,
        39055,
        39056,
        39057,
        39058,
        39059,
        39060,
        39061,
        39062,
        39063
    )

    @JvmField
    val CHUCHU_QUESTS: Set<Int> = setOf(
        QuestConstants.CHU_CHU_DAILY_QUEST,
        39017,
        39018,
        39019,
        39020,
        39021,
        39022,
        39023,
        39024,
        39025,
        39026,
        39027,
        39028,
        39029,
        39030,
        39031,
        39032,
        // also given by Lyck (area 208), not in the parent quest's pool,
        39033,
        39064,
        39065,
        39066,
        39067,
        39068,
        39069,
        39070
    )

    @JvmField
    val LACHELEIN_QUESTS: Set<Int> = setOf(
        QuestConstants.LACHELEIN_DAILY_QUEST,
        34381,
        34382,
        34383,
        34384,
        34385,
        34386,
        34387,
        34388,
        34389,
        34390,
        34391,
        34392,
        34393,
        // also given in Lachelein (area 210), not in the parent quest's pool,
        34394
    )

    @JvmField
    val ARCANA_QUESTS: Set<Int> = setOf(
        QuestConstants.ARCANA_DAILY_QUEST,
        39038,
        39039,
        39040,
        39041,
        39042,
        39043,
        39044,
        39045,
        39046,
        39047,
        39048,
        // also given in Arcana (area 213), not in the parent quest's pool,
        39049,
        39050
    )

    @JvmField
    val MORASS_QUESTS: Set<Int> = setOf(
        QuestConstants.MORASS_DAILY_QUEST,
        34276,
        34277,
        34278,
        34279,
        34280,
        34281,
        34282,
        34283,
        34284,
        34285,
        34286,
        34287,
        34288,
        34289,
        34290,
        34291,
        34292,
        34293,
        39073,
        // Morass (area 217) quests outside the parent quest's pool; 34246/39074 are steps of 34296/34295,
        34246,
        34294,
        34295,
        34296,
        39074
    )

    @JvmField
    val ESFERA_QUESTS: Set<Int> = setOf(
        QuestConstants.ESFERA_DAILY_QUEST,
        34780,
        34781,
        34782,
        34783,
        34784,
        34785,
        34786,
        34787,
        34788,
        34789,
        34790,
        34791,
        34792,
        34793,
        34794,
        34795,
        34796,
        34797,
        34798,
        34799
    )

    @JvmField
    val CERNIUM_QUESTS: Set<Int> = setOf(
        QuestConstants.CERNIUM_DAILY_QUEST,
        39820,
        39821,
        39822,
        39823,
        39824,
        39825,
        39923,
        39924,
        39925,
        39926,
        39927,
        39928
    )

    @JvmField
    val HOTEL_ARCUS_QUESTS: Set<Int> = setOf(
        QuestConstants.HOTEL_ARCUS_DAILY_QUEST,
        38151,
        38152,
        38153,
        38154,
        38155,
        38156
    )

    //This list contains all quests that use m0=x where x is count for mob count tracking instead of the default qr
    @JvmField
    val M0_QR_QUESTS: Set<Int> = setOf(
        39820,
        39821,
        39822,
        39823,
        39824,
        39825,
        39923,
        39924,
        38151,
        38152
    )

    /**
    * Day on which "weeklyRepeat" quests become available again (at midnight in the reset time zone, ResetClock).
    */
    @JvmField
    val QUEST_WEEKLY_RESET_DAY: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY
    /**
    * When true, quest requests sent by the client are checked against all Quest.wz requirements
    * (quest chains, jobs, quest records, skills, equips, world, time windows, repeat timers), like the official
    * server does. Quests started from scripts (sm.startQuest) keep the old, lenient checks so existing scripts
    * keep working.
    */
    const val STRICT_QUEST_REQUIREMENTS: Boolean = true

    @JvmField
    val REPEATABLE_QUESTS: Set<Int> = setOf(
        23947, //Purchasing a disguise | Black wings hat quest,
        3901 //Tigun the Guard at the Palace
    )


    /**
    * Quests the client asks to accept on its own (hidden auto-start markers) that the reference server never starts
    * and never answers.
    */
    @JvmField
    val IGNORED_ACCEPT_QUESTS: Set<Int> = setOf(
        10732, 10734, 10736, 10738, 10740, 10742, 10744, 10746, 10748, 10750, 10752, 10754, 10762, 10764,
        10766, 10768, 10770, 10772, 10774, 10776, 10778, 10780, 10782, 10784, 14431, 15148, 15528, 15530,
        15532, 15534, 15536, 15538, 15540, 15542, 15544, 15546, 15548, 15550, 16019, 16021, 16023, 16025,
        16027, 16029, 16450, 16451, 16452, 16453, 16454, 16455, 16486, 16487, 16488, 16751, 16752, 16753,
        16754, 16874, 16875, 16876, 18938, 20767, 20768, 26024, 29015, 29906, 29907, 33189, 33190, 33243,
        33265, 33267, 36100, 36101, 36103, 36104, 36105, 36106, 36107, 36108, 36109, 36110, 36111, 36112,
        36113, 36114, 36115, 36116, 36117, 39300, 39301, 39303, 39305, 39306, 39307, 39309, 39318, 39319,
        39320, 39321, 39326, 39327, 39332, 39333, 39339, 39340, 39361, 39362, 39363, 39370, 39371, 39372,
        39373, 39374, 62154, 100528
    )

    const val GROWTH_SPURT_SLV: Int = 59340
    const val GROWTH_SPURT_EXP: Int = 59341

    @JvmField
    val EX_ONLY_RECORDS: Set<Int> = setOf(
        UNION_SYNERGY_BOARD, UNION_COIN, UNION_PRESET, QUEST_ALERT,
        503392, 503155, 503144, 503153, 503382, 503135, 503136, 503137, 503138, 503383, WORLD_LEAP_TRY
    )

    @JvmStatic
    fun getWhStorageQuestValByTemplateID(templateId: Int): String? {
        if (templateId in 9304000..9304008) {
            return ((templateId % 10) + 1).toString()
        }
        return null
    }

    @JvmStatic
    fun isSpamQuest(scriptName: String): Boolean =
        scriptName.contains("63360") || scriptName.contains("7707") || scriptName.contains("36102")

    @JvmStatic
    fun isSurpriseMissionQuest(questId: Int): Boolean = questId > 49_000 && questId < 50_000

    @JvmStatic
    fun getSurpriseMissionQuestIds(): List<Int> = listOf(
        49001, 49002, 49003, 49004, 49005,
        49006, 49007, 49008, 49009, 49010,
        49011, 49012, 49013, 49014, 49015,
        49016, 49017, 49018,
    )

    @JvmStatic
    fun is2QrQuest(questId: Int): Boolean = questId == SURPRISE_MISSION_QUEST_ID || isSurpriseMissionQuest(questId) ||
        questId == 3463 || questId == 3875 || questId == 3881 || questId == 31063 || questId == 25973
}
