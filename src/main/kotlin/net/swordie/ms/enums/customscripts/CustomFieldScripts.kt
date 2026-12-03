package net.swordie.ms.enums.customscripts

import net.swordie.ms.client.character.home.Home

/** The field scripts that are written for a specific map rather than loaded from the map data. */
enum class CustomFieldScripts(private val id: Int) {
    easy_zakum_enter(280030200),
    hard_hilla_enter(262031300),
    jaguar_habitat(931000500),
    ninja_jumpquest_in(800040210),
    neo_castle_up(993190400),
    fifth_job_magnus_spawn(940100200),

    /** Explorer / Dual Blade start: the Skip/Play choice for each new character, not only the map's first. */
    enter_maple(10000),

    /** Cannoneers start here (no script in the map data): the play style question. */
    cannon_tuto_start(3000600),

    /** Cannoneer tutorial: Bedroom, after the cannon scene (cannon_tuto_direction2) left the screen locked. */
    cannon_tuto_bedroom(912060500),

    /** Cannoneer tutorial: Shallow Beach, after the shipwreck scene left the screen locked. */
    cannon_tuto_beach(3000100),

    /** Hayato story: Hideyoshi, Tadakatsu and the Oda Pursuers (57153-57155). */
    honnouji_east_wall(807050200),

    /** Phantom story: The Sneakiest Secretary (25416), the Black Wing Henchmen's trap. */
    phantom_secretary_trap(931050220),

    /** Kain story: Whispershot (39403) - the Regulator's Wooden Boxes. */
    kain_east_side_1(410000416),

    /** Temple of Time: Memory Lane 5 - Whale of Time (3505). */
    time_lane_test_1(270010500),

    /** Temple of Time: Road of Regrets 5 - Ice Knight (3512). */
    time_lane_test_2(270020500),

    /** Temple of Time: Road to Oblivion 5 - Temple Guardian (3519). */
    time_lane_test_3(270030500),

    /** Rose Garden: Hidden Garden 3 - King Castle Golem (31042). */
    rose_garden_golem(211080600),

    /** Twilight Perion: Spirit Zone Limbo - Manji's test, Ghostwood Stumpy (31930). */
    twilight_manji_test(273060000),

    /** Explorer story: Way to the Beach - Pirate versus Rabbit (32254). */
    explorer_way_to_beach(912090000),

    /** Explorer story: Thief Hideout - The Hidden Room (32259). */
    explorer_hidden_room(910350240),

    /** Explorer story: Phantom on the Small Bridge (32340-32342). */
    explorer_small_bridge(130030006),

    /** Explorer story: Evan's lost piglet (32330). */
    explorer_farm_entrance(100030400),

    /** Xenon story: Encounter (23708) - Beryl. */
    xenon_alchemy_lab(926160001),

    /** Cygnus Knights: The Lost Treasure (20850) - the Master of Disguise. */
    cygnus_tiru_forest(130010120),

    /** Cygnus Knights: Into the Secret Passage (20944/20947). */
    cygnus_secret_passage(930030005),

    /** Aran: To the Sealed Garden (21739) - the Nependeath stem. */
    aran_strolling_path(200060001),

    /** Aran: Catch the Shadow Knight! (21747). */
    aran_sealed_temple(925040100),

    /** Zero's story: Unexpected Encounter (40207), The Rescue (40209). */
    zero_dark_cave(323090220),

    /** Zero's story: The Right Choice (40704). */
    zero_lost_time(328090310),

    /** Commerci: The Raging River (17703), [Mission] Eliminate Riverson (17922). */
    commerci_canal_end(865020500),

    /** Explorer pirates: Investigating the Discovery (1501). */
    navigator_relic_room(912070000),

    /** Saffron's Herb Field: the lecture's Silver Herbs (3195, 3196). */
    ardentmill_herb_field(Ardentmill.HERB_FIELD),

    /** Cole's Mine: the lecture's Silver Veins (3197, 3198). */
    ardentmill_mine(Ardentmill.MINE),

    /** The Home field (fieldType 500), as the house maps' own onUserEnter: Home actors. */
    myHomeOnUserEnter(Home.HOME_FIELD);

    fun getVal(): Int = id

    companion object {
        @JvmStatic
        fun getByVal(id: Int): CustomFieldScripts? = values().firstOrNull { it.getVal() == id }

        /** The two Ardentmill lecture maps, next to the enum so the ids are named. */
        private object Ardentmill {
            const val HERB_FIELD: Int = 910001001
            const val MINE: Int = 910001002
        }
    }
}
