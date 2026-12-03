package net.swordie.ms.constants

import net.swordie.ms.ServerSettings
import net.swordie.ms.life.drop.DropInfo
import net.swordie.ms.util.ResetClock
import net.swordie.ms.util.Util
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Collections
import java.util.LinkedHashSet
import java.util.stream.Collectors

/**
 * The Royal Style (SSB) pools: the cosmetic drops each one rolls, and which of them is in use.
 *
 * The pools rotate on their own when [CustomConstants.SSB_AUTOMATIC_ROTATION] is on (ssb.rotationDays in
 * server.properties: the days each pool stays), which is the default; otherwise [CURRENT_SSB] picks one.
 */
object SSBConstants {

    @JvmField
    var CURRENT_SSB = 1

    @JvmField
    val SSBStartDate: LocalDate = LocalDate.of(2022, 4, 22)

    @JvmField
    val SSBs: MutableList<Set<DropInfo>> = ArrayList()

    @JvmStatic
    fun getCurrentSSBInfo(): Set<DropInfo>? {
        if (CustomConstants.SSB_AUTOMATIC_ROTATION) {
            // ssb.rotationDays in server.properties: days each pool stays (default 14); 0 = every pool at once
            val rotationDays = ServerSettings.getInt("ssb.rotationDays", 14)
            if (rotationDays <= 0) {
                return allSsbInfos()
            }
            val daysSinceStart = ChronoUnit.DAYS.between(SSBStartDate, ResetClock.today()).toInt()
            val index = daysSinceStart / rotationDays % SSBs.size
            return SSBs[index]
        }
        return when (CURRENT_SSB) {
            1 -> SSB_INFOS_1
            2 -> SSB_INFOS_2
            3 -> SSB_INFOS_3
            4 -> SSB_INFOS_4
            5 -> SSB_INFOS_5
            6 -> SSB_INFOS_6
            7 -> SSB_INFOS_7
            8 -> SSB_INFOS_8
            9 -> SSB_INFOS_9
            10 -> SSB_INFOS_10
            11 -> SSB_INFOS_11
            12 -> SSB_INFOS_12
            13 -> SSB_INFOS_13
            14 -> SSB_INFOS_14
            15 -> SSB_INFOS_15
            16 -> SSB_INFOS_16
            17 -> SSB_INFOS_17
            18 -> SSB_INFOS_18
            19 -> SSB_INFOS_19
            // Default
            else -> null
        }
    }

    @JvmStatic
    fun getCurrentSsbItemIds(): Set<Int> =
        getCurrentSSBInfo()!!.stream().map { it.getItemID() }.collect(Collectors.toSet())

    // Pyonta - Adventure
    @JvmField
    val SSB_INFOS_1: Set<DropInfo> = Util.makeSet(
        // Green Leaf Set
        DropInfo(1003079, 1), // Green Leaf Hat
        DropInfo(1052245, 1), // Green Leaf Overall
        DropInfo(1072438, 1), // Green Leaf Shoes

        // Crystal Alchemist Set
        DropInfo(1005131, 1), // Alchemist Gem
        DropInfo(1053295, 1), // Alchemist Cloth
        DropInfo(1073269, 1), // Alchemist Shoes
        DropInfo(1103086, 1), // Alchemist Backpack

        // Erda Set
        DropInfo(1005174, 1), // Erda Hat
        DropInfo(1053318, 1), // Erda Outfit
        DropInfo(1073283, 1), // Erda Shoes
        DropInfo(1103108, 1), // Erda Cape
        DropInfo(1702841, 1), // Erda Weapon

        // Cursed Hunter Set
        DropInfo(1005325, 1), // Cursed Hunter Hood
        DropInfo(1053404, 1), // Cursed Hunter Suit
        DropInfo(1073341, 1), // Cursed Hunter Shoes
        DropInfo(1103176, 1), // Cursed Hunter Cape
        DropInfo(1702906, 1), // Cursed Bow

        // Dark/Light Executor Sets
        DropInfo(1005378, 1), // Dark Executor Hat
        DropInfo(1005379, 1), // Light Executor Hat
        DropInfo(1053449, 1), // Dark Executor Garb
        DropInfo(1053450, 1), // Light Executor Garb
        DropInfo(1702932, 1), // Dark Executor Weapoon Skin
        DropInfo(1702933, 1), // Light Executor Weapon Skin

        // Kao Set
        DropInfo(1005402, 1), // Kao Hood
        DropInfo(1053473, 1), // Kao Robes
        DropInfo(1073380, 1), // Kao Shoes
        DropInfo(1103214, 1), // Kao Cape
        DropInfo(1702947, 1), // Kao Scroll

        // Pink Bean's Set
        DropInfo(1053517, 1), // Pink Bean Hoodie
        DropInfo(1103234, 1), // Pink Bean Tail
        DropInfo(1702996, 1), // Pink Bean's Yummy Meat

        // Fog Admiral Set
        DropInfo(1005499, 1), // Fog Admiral Hat
        DropInfo(1053543, 1), // Fog Admiral
        DropInfo(1073428, 1), // Fog Admiral Boots
        DropInfo(1103243, 1), // Blue Waves
        DropInfo(1702981, 1), // Black Wave

        // Tranquil Sage Set
        DropInfo(1000112, 1), // Tranquil Sage Hat [M]
        DropInfo(1001134, 1), // Tranquil Sage Hat [F]
        DropInfo(1050557, 1), // Tranquil Sage Outfit [M]
        DropInfo(1051627, 1), // Tranquil Sage Outfit [F]
        DropInfo(1073432, 1), // Tranquil Sage Shoes
        DropInfo(1103246, 1), // Tranquil Sage Cape
        DropInfo(1115209, 1), // Sage Chat Ring
        DropInfo(1115310, 1), // Sage Label Ring
        DropInfo(1703017, 1), // Sage Firefly

        // Forest Glimmerfox Set
        DropInfo(1005576, 1), // Forest Glimmerfox Hat
        DropInfo(1053610, 1), // Forest Glimmerfox Outfit
        DropInfo(1073460, 1), // Forest Glimmerfox Shoes
        DropInfo(1103275, 1), // Forest Glimmerfox Cape
        DropInfo(1703019, 1), // Forest Glimmerfox Weapon

        // Night Glimmerfox Set
        DropInfo(1005577, 1), // Night Glimmerfox Hat
        DropInfo(1053611, 1), // Night Glimmerfox Outfit
        DropInfo(1073461, 1), // Night Glimmerfox Shoes
        DropInfo(1103276, 1), // Night Glimmerfox Cape
        DropInfo(1703020, 1), // Night Glimmerfox Weapon

        // Combat Military Academy Set
        DropInfo(1005578, 1), // Combat Military Academy Hat (M)
        DropInfo(1005581, 1), // Combat Military Academy Hat (F)
        DropInfo(1053612, 1), // Combat Military Academy Outfit (M)
        DropInfo(1053613, 1), // Combat Military Academy Outfit (F)
        DropInfo(1073462, 1), // Combat Military Academy Shoes
        DropInfo(1103277, 1), // Combat Military Academy Cape
        DropInfo(1703021, 1), // Combat Military Academy Weapon

        // Divine Crow Set
        DropInfo(1005616, 1), // Divine Crow Hat
        DropInfo(1022297, 1), // Divine Crow Eyepatch
        DropInfo(1053631, 1), // Divine Crow Outfit (M)
        DropInfo(1053632, 1), // Divine Crow Outfit (F)
        DropInfo(1073480, 1), // Divine Crow Shoes (M)
        DropInfo(1073481, 1), // Divine Crow Shoes (F)
        DropInfo(1103297, 1), // Divine Crow Cape
        DropInfo(1703040, 1), // Divine Crow Weapon

        // Yeti's Set
        DropInfo(1005657, 1), // Yeti Horn
        DropInfo(1053641, 1), // Me Yeti Too
        DropInfo(1703050, 1), // Yeti Mic

        // Squirrelbear Explorer Set
        DropInfo(1005702, 1), // Squirrelbear Explorer Cap
        DropInfo(1005703, 1), // Squirrelbear Explorer Goggles
        DropInfo(1050574, 1), // Squirrelbear Boy Member
        DropInfo(1051646, 1), // Squirrelbear Girl Member
        DropInfo(1073509, 1), // Squirrelbear Explorer Shoes
        DropInfo(1103315, 1), // Squirrelbear Explorer Backpack
        DropInfo(1703061, 1), // Squirrelbear Camera

        DropInfo(1003083, 1), // Sprout Hat
        DropInfo(1005461, 1), // Pink Bean Horns
        DropInfo(1103011, 1), // The Erda Flow
        DropInfo(1103151, 1), // Black Mage's Aura
        DropInfo(1103179, 1), // Adventurer Cape
        DropInfo(1702891, 1), // Erda Scribbles
    )

    // Pyonta - Autumn and Spring
    @JvmField
    val SSB_INFOS_2: Set<DropInfo> = Util.makeSet(
        // Cutie Rice Cake Set
        DropInfo(1004470, 1), // Fluffy Trapper Hat
        DropInfo(1052912, 1), // Quilting Fashion King
        DropInfo(1702576, 1), // Ground Pounder

        // Master Flora Set
        DropInfo(1004777, 1), // Flower Garden Morning
        DropInfo(1050427, 1), // Pure Dew
        DropInfo(1051495, 1), // Crystal Dew
        DropInfo(1102932, 1), // Alicia's Flower Wings
        DropInfo(1070080, 1), // Navillera Loafers
        DropInfo(1071097, 1), // Navillera Flats
        DropInfo(1702689, 1), // Fairy Flora

        // Sweetheart Set
        DropInfo(1004852, 1), // Sweetheart Hat
        DropInfo(1050438, 1), // Sweetheart Shirt
        DropInfo(1051506, 1), // Sweetheart Dress
        DropInfo(1073175, 1), // Sweetheart Shoes
        DropInfo(1073176, 1), // Sweetheart Slippers
        DropInfo(1102964, 1), // Sweetheart's Affection
        DropInfo(1702717, 1), // Glow Stick of Love

        // Pumpkin Star Set
        DropInfo(1004873, 1), // Pumpkin Planet
        DropInfo(1012601, 1), // Toothy Smirk
        DropInfo(1012602, 1), // Squinting Toothy Smirk
        DropInfo(1050441, 1), // Pumpkin Galaxy
        DropInfo(1051509, 1), // Pumpkin Milky Way
        DropInfo(1073183, 1), // Pumpkin Cookie
        DropInfo(1073184, 1), // Pumpkin Soup
        DropInfo(1102974, 1), // Stellar Specters
        DropInfo(1702726, 1), // Pumpkin Star

        // Cherry Pop Set
        DropInfo(1004954, 1), // Cherry on Top
        DropInfo(1004955, 1), // Cherry Bomb
        DropInfo(1050456, 1), // Cherry Trimmings
        DropInfo(1051523, 1), // Cherry Glaze
        DropInfo(1070088, 1), // Cherry Strut
        DropInfo(1071105, 1), // Cherry Sashay
        DropInfo(1103013, 1), // Blossom Breeze
        DropInfo(1702759, 1), // Charming Cherry Pop

        // Preppy Sprout Set
        DropInfo(1004975, 1), // Preppy Sprout Hat
        DropInfo(1050463, 1), // Preppy Sprout Suit
        DropInfo(1051530, 1), // Preppy Sprout Garb
        DropInfo(1073226, 1), // Preppy Sprout Boaters
        DropInfo(1103023, 1), // Dream Breeze
        DropInfo(1702770, 1), // Fancy Feather Quill

        // Raindrop Set
        DropInfo(1005152, 1), // Squirrel Hairband
        DropInfo(1053305, 1), // Raindrop Raincoat
        DropInfo(1073273, 1), // Raindrop Boots
        DropInfo(1103096, 1), // Squirrel Tail
        DropInfo(1702830, 1), // Spring Rain Parasol

        // Maple Gumshoe Set
        DropInfo(1005168, 1), // Maple Gumshoe's Fedora
        DropInfo(1053314, 1), // Maple Gumshoe's Coat
        DropInfo(1073281, 1), // Maple Gumshoe's Gumshoes
        DropInfo(1103103, 1), // Maple Gumshoe's File Fairy
        DropInfo(1702836, 1), // Maple Gumshoe's Tablet

        // Camelia Set
        DropInfo(1005280, 1), // Camelia Newsboy Cap
        DropInfo(1005281, 1), // Camelia Tea Bonnet
        DropInfo(1050509, 1), // Camelia Tea Livery
        DropInfo(1051579, 1), // Camelia Tea Dress
        DropInfo(1070107, 1), // Camelia Loafers
        DropInfo(1071123, 1), // Camelia Pumps
        DropInfo(1103157, 1), // Glittering Elegance Cape
        DropInfo(1702887, 1), // Camelia Tea Time

        // Victoria Island Floral Crowns:
        DropInfo(1005424, 1), // Henesys Floral Crown
        DropInfo(1005425, 1), // Lith Harbor Floral Crown
        DropInfo(1005426, 1), // Perion Floral Crown
        DropInfo(1005427, 1), // Ellinia Floral Crown
        DropInfo(1005428, 1), // Kerning City Floral Crown
        DropInfo(1005429, 1), // Nautilus Floral Crown

        // Yellow Anorak Set
        DropInfo(1005436, 1), // Yellow Anorak Hat
        DropInfo(1053505, 1), // Yellow Oversized Anorak

        // Sunshine Fox Set
        DropInfo(1005533, 1), // Sunshine Fox Hat
        DropInfo(1053574, 1), // Sunshine Fox Outfit
        DropInfo(1073438, 1), // Sunshine Fox Vines
        DropInfo(1103250, 1), // Sunshine Fox Tail
        DropInfo(1702997, 1), // Sunshine Fox Friends

        // Ruffled Ghost Set
        DropInfo(1005634, 1), // Spooky Hood
        DropInfo(1053637, 1), // Fluttering Ruffles
        DropInfo(1073487, 1), // Ruffled Ghost Shoes
        DropInfo(1703047, 1), // Spooky Wrath

        // Henesys Picnic Set
        DropInfo(1005839, 1), // Prick-eared Henesys
        DropInfo(1053750, 1), // Henesys Strolling Fashion
        DropInfo(1073565, 1), // Dreamy Forest Trail
        DropInfo(1103360, 1), // Mushroom's Song
        DropInfo(1703118, 1), // Henesys Collector

        DropInfo(1004870, 1), // Hallowkitty's Witch Hat
        DropInfo(1005169, 1), // Picnic Maki Hairpin
        DropInfo(1005170, 1), // Picnic Fruit Hairpin
        DropInfo(1005171, 1), // Picnic Musubi Hairpin
        DropInfo(1005172, 1), // Picnic Snapback Hat
        DropInfo(1005267, 1), // Hallowkitty's Neon Hat
        DropInfo(1050533, 1), // Marron Glacé [M]
        DropInfo(1051604, 1), // Marron Glacé [F]
        DropInfo(1053247, 1), // Fall Oversized Jacket
        DropInfo(1103104, 1), // Picnic Balloons
        DropInfo(1103106, 1), // Picnic Time
    )

    // Pyonta - Collab (Anime)
    @JvmField
    val SSB_INFOS_3: Set<DropInfo> = Util.makeSet(
        // Naruto & FMA
        DropInfo(1002998, 1), // Edwin Wig
        DropInfo(1002999, 1), // Fire Shadow Hair
        DropInfo(1003000, 1), // Cherry Blossom Hair
        DropInfo(1003001, 1), // Chaos Metallic Helmet
        DropInfo(1052210, 1), // Alchemist Overall
        DropInfo(1052211, 1), // Fire Shadow Suit
        DropInfo(1052212, 1), // Cherry Blossom Suit
        DropInfo(1052213, 1), // Chaos Armor
        DropInfo(1072404, 1), // Alchemist Shoes
        DropInfo(1072405, 1), // Ninja Shoes
        DropInfo(1072406, 1), // Chaos Metallic Shoes
        DropInfo(1702235, 1), // Metallic Arm

        // SAO
        DropInfo(1052676, 1), // Kirito's Outfit
        DropInfo(1052677, 1), // Asuna's Dress
        DropInfo(1052678, 1), // Leafa's Dress
        DropInfo(1052684, 1), // Heathcliff's Armor
        DropInfo(1052685, 1), // Yui's Dress
        DropInfo(1072873, 1), // Asuna's Shoes
        DropInfo(1072875, 1), // Leafa's Shoes
        DropInfo(1072883, 1), // Heathcliff's Boots
        DropInfo(1072884, 1), // Yui's Anklet
        DropInfo(1082558, 1), // Kirito's Gloves
        DropInfo(1082563, 1), // Heathcliff's Gloves
        DropInfo(1082564, 1), // Yui's Gloves
        DropInfo(1102641, 1), // Yui's Spirit
        DropInfo(1102642, 1), // Yui's Wings

        // AoT
        DropInfo(1004397, 1), // Cleaning Bandanna
        DropInfo(1004398, 1), // Sitting Eren
        DropInfo(1004399, 1), // Sitting Mikasa
        DropInfo(1004400, 1), // Sitting Armin
        DropInfo(1004401, 1), // Sitting Levi
        DropInfo(1004402, 1), // Sitting Colossal Titan
        DropInfo(1012509, 1), // Hange's Glasses
        DropInfo(1012510, 1), // Sasha's Delicious Bread
        DropInfo(1012511, 1), // Cleaning Mask
        DropInfo(1052870, 1), // Cadet Corps Uniform
        DropInfo(1073027, 1), // ODM Gear
        DropInfo(1102786, 1), // Titan Escape
        DropInfo(1102787, 1), // Scout Regiment Cape
        DropInfo(1112177, 1), // Attack on Titan Label Ring
        DropInfo(1112289, 1), // Attack on Titan Word Bubble Ring
        DropInfo(1702556, 1), // Blade
        DropInfo(1702557, 1), // Duster

        // Re:ZERO
        DropInfo(1004858, 1), // Puck's Hat
        DropInfo(1004859, 1), // Felt's Ribbon
        DropInfo(1004860, 1), // Elsa's Flower Accessory
        DropInfo(1053104, 1), // Emilia Overall Outfit
        DropInfo(1053105, 1), // Subaru's Track Suit
        DropInfo(1053106, 1), // Felt Overall Outfit
        DropInfo(1053107, 1), // Priscilla's Dress
        DropInfo(1073177, 1), // Emilia's Heels
        DropInfo(1073178, 1), // Subaru's Sneakers
        DropInfo(1073179, 1), // Felt's Gloves
        DropInfo(1073180, 1), // Priscilla's Heels
        DropInfo(1082712, 1), // Felt's Shoes
        DropInfo(1102966, 1), // Puck's Cape

        // Eva
        DropInfo(1005081, 1), // Asuka Hat
        DropInfo(1005082, 1), // 4th Angel Hat
        DropInfo(1053278, 1), // Asuka Plugsuit
        DropInfo(1053279, 1), // Rei Plugsuit
        DropInfo(1103071, 1), // AT Field

        // CCS CC
        DropInfo(1005138, 1), // Sakura's Hair Ornament
        DropInfo(1005176, 1), // Kero-chan Hood
        DropInfo(1005177, 1), // Sakura Battle Costume Hat
        DropInfo(1005178, 1), // Perched Kero-chan
        DropInfo(1005179, 1), // Perched Sakura-chan
        DropInfo(1005180, 1), // Perched Syaoran-kun
        DropInfo(1005181, 1), // Perched Tomoyo-chan
        DropInfo(1005182, 1), // Syaoran Battle Costume Hat
        DropInfo(1053321, 1), // Kero-chan Bodysuit
        DropInfo(1053322, 1), // Sakura Battle Costume Outfit
        DropInfo(1053323, 1), // Syaoran Battle Costume Outfit
        DropInfo(1053324, 1), // Tomoeda Middle School Female Winter Uniform
        DropInfo(1053325, 1), // Tomoeda Middle School Male Winter Uniform
        DropInfo(1073284, 1), // Sakura Battle Costume Shoes
        DropInfo(1073285, 1), // Tomoeda Middle School Male Shoes
        DropInfo(1073286, 1), // Tomoeda Middle School Female Shoes
        DropInfo(1073287, 1), // Syaoran Battle Costume Shoes
        DropInfo(1103112, 1), // Superfan Tomoyo

        // Isekai Quartet
        DropInfo(1005406, 1), // Albedo Hairdo Hat
        DropInfo(1005407, 1), // Megumin Hairdo Hat
        DropInfo(1005408, 1), // Shalltear Hairdo Hat
        DropInfo(1012701, 1), // Megumin Eye Patch
        DropInfo(1053480, 1), // Rem Outfit
        DropInfo(1053481, 1), // Albedo Outfit
        DropInfo(1053482, 1), // Shalltear Outfit
        DropInfo(1053483, 1), // Aqua Outfit
        DropInfo(1053484, 1), // Megumin Outfit
        DropInfo(1053485, 1), // Tanya Outfit
        DropInfo(1073383, 1), // Rem Shoes
        DropInfo(1073384, 1), // Aqua Shoes
        DropInfo(1073385, 1), // Megumin Shoes
        DropInfo(1073386, 1), // Tanya Shoes
        DropInfo(1702949, 1), // Ains Weapon
    )

    // Pyonta - Collab (other)
    @JvmField
    val SSB_INFOS_4: Set<DropInfo> = Util.makeSet(
        // Maple x Mabi x DFO
        DropInfo(1003842, 1), // Succubus Hat
        DropInfo(1003844, 1), // Nao Hat
        DropInfo(1003845, 1), // Lorna and Pan Hat
        DropInfo(1003846, 1), // Danjin Hat
        DropInfo(1003847, 1), // Slayer Wig
        DropInfo(1003860, 1), // Seria Wig
        DropInfo(1051349, 1), // Succubus Dress
        DropInfo(1072816, 1), // Succubus Shoes
        DropInfo(1082525, 1), // Succubus Gloves
        DropInfo(1102554, 1), // Succubus Wings

        // PSY
        DropInfo(1003963, 1), // PSY Hat
        DropInfo(1022207, 1), // PSY Sunglasses
        DropInfo(1052664, 1), // Gentleman Bow Tie Suit
        DropInfo(1052665, 1), // Gentleman Suit
        DropInfo(1072864, 1), // PSY Shoes

        // LINE FRIENDS
        DropInfo(1005314, 1), // CONY Hood
        DropInfo(1005316, 1), // LEONARD Hood
        DropInfo(1005317, 1), // SALLY Hood
        DropInfo(1005318, 1), // Snoozing SALLY Topper
        DropInfo(1053403, 1), // CONY Onesie
        DropInfo(1053405, 1), // LEONARD Onesie
        DropInfo(1053406, 1), // SALLY Onesie
        DropInfo(1082735, 1), // CONY Gloves
        DropInfo(1082737, 1), // LEONARD Gloves
        DropInfo(1082738, 1), // SALLY Gloves
        DropInfo(1103170, 1), // Peek-a-Boo CONY
        DropInfo(1115074, 1), // BROWN Chat Ring
        DropInfo(1115075, 1), // CONY Chat Ring
        DropInfo(1115076, 1), // LEONARD Chat Ring
        DropInfo(1115077, 1), // CHOCO Chat Ring
        DropInfo(1115078, 1), // SALLY Chat Ring
        DropInfo(1115163, 1), // BROWN Label Ring
        DropInfo(1115164, 1), // CONY Label Ring
        DropInfo(1115165, 1), // LEONARD Label Ring
        DropInfo(1115166, 1), // CHOCO Label Ring
        DropInfo(1115167, 1), // SALLY Label Ring
        DropInfo(1702894, 1), // Ice Cream CONY
        DropInfo(1702896, 1), // LEONARD’s Leafy Greens
        DropInfo(1702897, 1), // SALLY’s Skateboard
        DropInfo(1702898, 1), // Gamboling CONY
        DropInfo(1702899, 1), // Valiant EDWARD

        // Crazy Arcade
        DropInfo(1005366, 1), // Bazzi Hat
        DropInfo(1005367, 1), // Dao Hat
        DropInfo(1053442, 1), // Bazzi Outfit
        DropInfo(1053443, 1), // Dao Outfit
        DropInfo(1073358, 1), // Bazzi Shoes
        DropInfo(1073359, 1), // Dao Shoes
        DropInfo(1082742, 1), // Bazzi Gloves
        DropInfo(1082743, 1), // Dao Gloves

        // BTS
        DropInfo(1005649, 1), // Mikrokosmos
        DropInfo(1005651, 1), // HOPE
        DropInfo(1005652, 1), // V Mask
        DropInfo(1005653, 1), // Light of the World Tree
        DropInfo(1005654, 1), // Piggybacking Wonky
        DropInfo(1005655, 1), // Heart's Desire
        DropInfo(1005656, 1), // Eclipse Feather
        DropInfo(1005658, 1), // Mellow Purple
        DropInfo(1032322, 1), // Black Chandelier
        DropInfo(1042422, 1), // Purple Poem
        DropInfo(1053640, 1), // Love Swan
        DropInfo(1062282, 1), // Deep Purple
        DropInfo(1073489, 1), // Silent Night
        DropInfo(1073490, 1), // Purple Breeze
        DropInfo(1082751, 1), // Holy Mystic
        DropInfo(1103304, 1), // Bombie
        DropInfo(1103305, 1), // Swan Serenade
        DropInfo(1115210, 1), // Black Swan Chat Ring
        DropInfo(1115311, 1), // Black Swan Label Ring
        DropInfo(1703049, 1), // Last Feather
        DropInfo(1703051, 1), // Army Bomb
        DropInfo(5010188, 1), // Onyx Swan

        // BUGCAT CAPOO
        DropInfo(1005729, 1), // BUGCAT CAPOO on the Head Hat
        DropInfo(1005730, 1), // BUGCAT CAPOO Hat
        DropInfo(1053681, 1), // BUGCAT CAPOO Outfit
        DropInfo(1115218, 1), // BUGCAT CAPOO Chat Ring
        DropInfo(1115319, 1), // BUGCAT CAPOO Label Ring
        DropInfo(1703062, 1), // Long Long BUGCAT CAPOO
        DropInfo(1703063, 1), // Muscle BUGCAT CAPOO
        DropInfo(5010191, 1), // With CAPOO!

        // Archery Club Set
        DropInfo(1005884, 1), // Glorious Face
        DropInfo(1005893, 1), // Fighting Hat
        DropInfo(1053781, 1), // Fighting Uniform
        DropInfo(1073588, 1), // Fighting Shoes
        DropInfo(1703135, 1), // Impressive Arrow


    )

    // Pyonta - Customizer
    @JvmField
    val SSB_INFOS_11: Set<DropInfo> = Util.makeSet(
        // Garden Sage Outfit Set
        DropInfo(1005897, 1), // Faded Light
        DropInfo(1005898, 1), // Covered Light
        DropInfo(1050603, 1), // Sage Ascension
        DropInfo(1051676, 1), // Fairy Flower
        DropInfo(1070123, 1), // Sage Ego
        DropInfo(1071139, 1), // Fairy Ego
        DropInfo(1103385, 1), // Garden Scent
        DropInfo(1703141, 1), // Thousand-Year Promise


        // Revenant Hunter Set
        DropInfo(1005899, 1), // Sign of Encroachment
        DropInfo(1050604, 1), // Slayer Black Clothes
        DropInfo(1051677, 1), // Hunter Black Clothes
        DropInfo(1073593, 1), // Immortal Walk
        DropInfo(1103386, 1), // Shouldering Nightmare
        DropInfo(1703142, 1), // Eastern Black Blade


        // Cyber Planet Set
        DropInfo(1005900, 1), // Cyber Rabbit Mask
        DropInfo(1050605, 1), // Last Survivor
        DropInfo(1051678, 1), // Ultimate Survivor
        DropInfo(1073594, 1), // Survivor Military Boots
        DropInfo(1103387, 1), // Battle Rifle
        DropInfo(1703143, 1), // Survivor Bangle


        // Happy Birthday Set
        DropInfo(1005901, 1), // Star Cone Hat
        DropInfo(1050606, 1), // Exciting Birthday
        DropInfo(1051679, 1), // Joyful Birthday
        DropInfo(1073595, 1), // Birthday Socks
        DropInfo(1103388, 1), // I Life Presents
        DropInfo(1703144, 1), // Birthday Popper


        // Retro Magic Girl and Boy Set
        DropInfo(1005902, 1), // Lyrical Pink Ribbon
        DropInfo(1005903, 1), // Lyrical Blue Ribbon
        DropInfo(1050607, 1), // Retro Magic Boy Suit
        DropInfo(1051680, 1), // Retro Magic Girl Dress
        DropInfo(1070124, 1), // Magical Blue Shoes
        DropInfo(1071140, 1), // Magical Pink Shoes
        DropInfo(1103389, 1), // Logging Into Magic World
        DropInfo(1703145, 1), // Heart-Dangling Broomstick


        // Starry Night Punisher Set
        DropInfo(1005904, 1), // Starlight Shadow
        DropInfo(1050608, 1), // Starry Night Ruling
        DropInfo(1051681, 1), // Starry Night Judgment
        DropInfo(1070125, 1), // Punisher Will
        DropInfo(1071141, 1), // Judgment Will
        DropInfo(1103390, 1), // Banquet of Light
        DropInfo(1703146, 1), // Starry Night Punisher


        // Rock Spirit Support Set
        DropInfo(1005905, 1), // Rock Spirit Beret
        DropInfo(1053800, 1), // Rock Spirit Raincoat
        DropInfo(1073601, 1), // Rock Spirit Boots
        DropInfo(1103395, 1), // Rock Spirit Glitter
        DropInfo(1703150, 1), // Rock Spirit Glowstick


        // Go! Puppy Car Set
        DropInfo(1005911, 1), // Puppy Toy Cap
        DropInfo(1005912, 1), // Puppy Neon Cap
        DropInfo(1050609, 1), // Kid Mechanic
        DropInfo(1051682, 1), // Kid Technician
        DropInfo(1073602, 1), // Toy Roller Skates
        DropInfo(1103396, 1), // Stop? Go!
        DropInfo(1703151, 1), // Go! Puppy Car


        // Ink Drawing Set
        DropInfo(1005913, 1), // Ink-colored Wide-brimmed Hat
        DropInfo(1005914, 1), // Ink-colored Veil
        DropInfo(1050610, 1), // Pure Dignity
        DropInfo(1051683, 1), // Noble Dignity
        DropInfo(1073603, 1), // Welcome Guest
        DropInfo(1103397, 1), // Plum Flower Painting
        DropInfo(1703152, 1), // Upright Heart


        // I'm a Rock Star Today! Set
        DropInfo(1005915, 1), // Skull Hairband
        DropInfo(1005916, 1), // Skull Bunny Ears
        DropInfo(1050611, 1), // Sweet Punk
        DropInfo(1051684, 1), // Cutie Punk
        DropInfo(1070126, 1), // Sweet Punk Boots
        DropInfo(1071142, 1), // Cutie Punk Shoes
        DropInfo(1103398, 1), // Rock Star Soul
        DropInfo(1703153, 1), // I'm a Rock Star Today!


        // Gray City Shiny Star Set
        DropInfo(1005917, 1), // Glory of Star
        DropInfo(1050612, 1), // Grey City Star
        DropInfo(1051685, 1), // Grey City Light
        DropInfo(1070127, 1), // Star Circuit
        DropInfo(1071143, 1), // Light Circuit
        DropInfo(1103399, 1), // City Stars
        DropInfo(1703154, 1), // Star Pride


        // Night Sky Ink Set
        DropInfo(1005918, 1), // White Wide-brimmed Hat
        DropInfo(1005919, 1), // Snow-white Tiger
        DropInfo(1050613, 1), // Moonlight Sentiment
        DropInfo(1051686, 1), // Starlight Sentiment
        DropInfo(1073604, 1), // Night Sky Lake
        DropInfo(1103400, 1), // Night Silk Overcoat
        DropInfo(1703155, 1), // Midnight Ink
    )

    // Pyonta - Dreamy
    @JvmField
    val SSB_INFOS_6: Set<DropInfo> = Util.makeSet(
        // Evening Orchid Set
        DropInfo(1004540, 1), // Evening Orchid Hoodie
        DropInfo(1052948, 1), // Evening Orchid
        DropInfo(1102837, 1), // Dreams Within Dreams
        DropInfo(1702594, 1), // Sweepy Orchid

        // Lachelein Fantasia Set
        DropInfo(1004845, 1), // Midnight Legacy
        DropInfo(1004846, 1), // Midnight Bloom
        DropInfo(1050435, 1), // Midnight Suit
        DropInfo(1051503, 1), // Pitch Dark Poem
        DropInfo(1073170, 1), // Midnight Steps
        DropInfo(1073171, 1), // Midnight Tiptoes
        DropInfo(1102959, 1), // Sultry Dream Wings
        DropInfo(1102960, 1), // Pure Dream Wings
        DropInfo(1702715, 1), // Lachelein Fantasia

        // Doll's Nightmare Set
        DropInfo(1005065, 1), // Drifting Heart Hair
        DropInfo(1005066, 1), // Serene Heart Hair
        DropInfo(1053257, 1), // Doll's Nightwear
        DropInfo(1073254, 1), // Half Bandage
        DropInfo(1103067, 1), // Bound by Dreams
        DropInfo(1702804, 1), // Take Me Too!

        // Flame Detective Set
        DropInfo(1005231, 1), // Detective Chappeau
        DropInfo(1005232, 1), // Detective Millinery
        DropInfo(1053352, 1), // Veritas Attire
        DropInfo(1053351, 1), // Cutie Pie Coat
        DropInfo(1073308, 1), // Cutie Pie Trainers
        DropInfo(1103138, 1), // Detective's Key
        DropInfo(1702865, 1), // Reflection of Truth

        // Frilly/Silly Pajama Sets
        DropInfo(1005275, 1), // Frilly Pink Pajama Hat (F)
        DropInfo(1005276, 1), // Silly Blue Pajama Hat (M)
        DropInfo(1012679, 1), // Pajama Eye Mask
        DropInfo(1053377, 1), // Frilly Pink Pajamas (F)
        DropInfo(1053378, 1), // Silly Blue Pajamas (M)
        DropInfo(1073324, 1), // Frilly Pink Pajama Slippers (F)
        DropInfo(1073325, 1), // Silly Blue Pajama Slippers (M)
        DropInfo(1702883, 1), // Pajama Party

        // Wish Fulfiller Set
        DropInfo(1005324, 1), // Wish Fulfiller Hat
        DropInfo(1050516, 1), // Wish Fulfiller Uniform [M]
        DropInfo(1051586, 1), // Wish Fulfiller Uniform [F]
        DropInfo(1070110, 1), // Snappy Delivery Shoes [M]
        DropInfo(1071126, 1), // Snappy Delivery Shoes [F]
        DropInfo(1103175, 1), // Speedy Petite Wings
        DropInfo(1702905, 1), // Wish Fulfiller Crossbody Tote

        // Sleepy Kitty/Bunny Sets
        DropInfo(1005506, 1), // Sleepy Kitty
        DropInfo(1005507, 1), // Sleepy Bunny
        DropInfo(1032315, 1), // Dreamy Glow
        DropInfo(1053546, 1), // Sweet Dreams
        DropInfo(1053547, 1), // Sleep Tight
        DropInfo(1103244, 1), // Dreamland

        // Outsized Sailor Coats/Drowsy Rabbit Series
        // Neckerchief Fascinators:
        DropInfo(1005283, 1), // Black
        DropInfo(1005284, 1), // Navy
        DropInfo(1005285, 1), // Purple
        DropInfo(1005286, 1), // Red
        DropInfo(1005287, 1), // Ivory
        // Outsized Sailor Coats:
        DropInfo(1053385, 1), // Brown & Black
        DropInfo(1053386, 1), // Black & Ivory
        DropInfo(1053387, 1), // Navy & White
        DropInfo(1053388, 1), // White & Purple
        DropInfo(1053389, 1), // White & Red
        // Plaid Pashminas:
        DropInfo(1103158, 1), // Brown
        DropInfo(1103159, 1), // Green
        DropInfo(1103160, 1), // Pink
        DropInfo(1103161, 1), // Purple
        DropInfo(1103162, 1), // Red
        DropInfo(1103163, 1), // Fuschia
        DropInfo(1103164, 1), // Ivory

        DropInfo(1073321, 1), // Throwback Loafers
        DropInfo(1115081, 1), // Drowsy Rabbit Chat Ring
        DropInfo(1115170, 1), // Drowsy Rabbit Label Ring
        DropInfo(1702888, 1), // Drowsy Bunny

        // Coral Memory Set
        DropInfo(1005564, 1), // Wave Dance
        DropInfo(1050556, 1), // Aquamarine Heaving Sea
        DropInfo(1051626, 1), // Aquamarine Torrent
        DropInfo(1073455, 1), // Memory Strand
        DropInfo(1103266, 1), // Swimming Light
        DropInfo(1703014, 1), // Coral Song

        // Blue Nightmare Set
        DropInfo(1005647, 1), // Blue Nightmare Fedora
        DropInfo(1005648, 1), // Blue Nightmare Hairpin
        DropInfo(1050569, 1), // Blue Nightmare Suit
        DropInfo(1051641, 1), // Blue Nightmare Dress
        DropInfo(1073488, 1), // Blue Nightmare Shoes
        DropInfo(1703048, 1), // Nightmare's Bloom

        // Master Maze Set
        DropInfo(1000115, 1), // Dusky Puzzle King Wig
        DropInfo(1001137, 1), // Dusky Clue Queen Wig
        DropInfo(1005619, 1), // Weight of the Trial
        DropInfo(1012729, 1), // Labyrinth Memory
        DropInfo(1050566, 1), // Lord of the Labyrinth
        DropInfo(1051638, 1), // Lady of the Labyrinth
        DropInfo(1073484, 1), // Solution Socks
        DropInfo(1103301, 1), // Escape Key
        DropInfo(1703043, 1), // Labyrinth's Delirium

        DropInfo(1012620, 1), // Squishy Face
        DropInfo(1012719, 1), // Eileen Blusher
        DropInfo(1053614, 1), // Prong Loose Fit
    )

    // Pyonta - Edgy
    @JvmField
    val SSB_INFOS_7: Set<DropInfo> = Util.makeSet(
        // Shadow Set
        DropInfo(1003934, 1), // Shadow Hood
        DropInfo(1012412, 1), // Bloody Tears
        DropInfo(1050305, 1), // Bloody Leo
        DropInfo(1051373, 1), // Bloody Jeanne
        DropInfo(1070057, 1), // Shadow Sandals
        DropInfo(1071074, 1), // Shadow Garter
        DropInfo(1102605, 1), // Shadow Peacemaker
        DropInfo(1702473, 1), // Shadow Executor

        // Schwarzer Set
        DropInfo(1004535, 1), // Schwarzer Beret
        DropInfo(1052946, 1), // Schwarzer Cross
        DropInfo(1073074, 1), // Schwarzer Boots
        DropInfo(1102835, 1), // Schwarzer Coat

        // Bloody Rose Set
        DropInfo(1000091, 1), // Bloody Guardian Hood
        DropInfo(1001113, 1), // Bloody Veil
        DropInfo(1012556, 1), // Vampire Eyes (Ruby)
        DropInfo(1050392, 1), // Bloody Guardian
        DropInfo(1051463, 1), // Bloody Bride
        DropInfo(1070073, 1), // Bloody Sneakers
        DropInfo(1071090, 1), // Bloody Heels
        DropInfo(1102869, 1), // Bloody Rose
        DropInfo(1702631, 1), // Bloody Fairytale

        // Umbral Set
        DropInfo(1004720, 1), // Umbral Cap
        DropInfo(1032262, 1), // Umbral Earrings
        DropInfo(1053022, 1), // Umbral Attire
        DropInfo(1053023, 1), // Umbral Coat
        DropInfo(1073132, 1), // Umbral Shoes
        DropInfo(1073133, 1), // Umbral Boots
        DropInfo(1102912, 1), // Umbral Cloak

        // Dark Musician Set
        DropInfo(1004834, 1), // Dark Musician Headphones
        DropInfo(1053091, 1), // Dark Musician Coat
        DropInfo(1073167, 1), // Dark Musician Shoes
        DropInfo(1102956, 1), // Dark Musician Scarf

        // Falling Darkness Set
        DropInfo(1005004, 1), // Falling Darkness Hat
        DropInfo(1053221, 1), // Falling Darkness Dress
        DropInfo(1053222, 1), // Falling Darkness Suit
        DropInfo(1103038, 1), // Falling Darkness Cape Type A [F]
        DropInfo(1103042, 1), // Falling Darkness Cape Type B [M]
        DropInfo(1115048, 1), // Falling Darkness Chat Ring
        DropInfo(1115137, 1), // Falling Darkness Label Ring

        // Master Blood Set
        DropInfo(1000096, 1), // Moonlit Night Hair
        DropInfo(1001119, 1), // Snowy Night Hair
        DropInfo(1005037, 1), // Crimson Fate Mark
        DropInfo(1005038, 1), // Crimson Fate Rosette
        DropInfo(1012633, 1), // Lost in Thought
        DropInfo(1050472, 1), // Crimson Fate Topcoat [M]
        DropInfo(1051539, 1), // Crimson Fate Topcoat [F]
        DropInfo(1070091, 1), // Crimson Fate Shoes [M]
        DropInfo(1071108, 1), // Crimson Fate Shoes [F]
        DropInfo(1103053, 1), // Crimson Fate Seal
        DropInfo(1702786, 1), // Blood Oath Weapon

        // One-Eyed Grim Reaper Set
        DropInfo(1005222, 1), // One-Eyed Grim Reaper Hat
        DropInfo(1012661, 1), // Reaper's Face
        DropInfo(1053346, 1), // Reaper's Robe
        DropInfo(1103131, 1), // Reaper's Cape
        DropInfo(1115079, 1), // Grim Reaper Chat Ring
        DropInfo(1115168, 1), // Grim Reaper Label Ring
        DropInfo(1702861, 1), // One-Eyed Grim Reaper Weapon

        // Ferocious Bunny Set
        DropInfo(1005327, 1), // Cool Bunny Ears
        DropInfo(1012684, 1), // Goth Bunny
        DropInfo(1053416, 1), // Ferocious Bunny Outfit
        DropInfo(1073342, 1), // Ferocious Rabbit Shoes
        DropInfo(1103177, 1), // Ferocious Devil Wings
        DropInfo(1702907, 1), // Fiery Trident

        // Jester Spirit Set
        DropInfo(1005585, 1), // Jester Spirit Hat (M)
        DropInfo(1005586, 1), // Jester Spirit Hat (F)
        DropInfo(1053617, 1), // Jester Spirit Outfit (M)
        DropInfo(1053618, 1), // Jester Spirit Outfit (F)
        DropInfo(1073464, 1), // Jester Spirit Shoes
        DropInfo(1103285, 1), // aa [Jester Spirit Cape]
        DropInfo(1703024, 1), // Jester Spirit Weapon

        // Mystery Club Set
        DropInfo(1005609, 1), // Enigmatic Clue Cap
        DropInfo(1005610, 1), // Enigmatic Spell Cap
        DropInfo(1050562, 1), // Clue King Garb
        DropInfo(1051634, 1), // Clue Queen Garb
        DropInfo(1073475, 1), // Shoes of Mystery
        DropInfo(1103293, 1), // Mysterious Fog
        DropInfo(1703037, 1), // Mace of Mystery

        // Darkness Chaser Set
        DropInfo(1005798, 1), // Darkness Chaser Hat
        DropInfo(1022303, 1), // Darkness Chaser Eye Accessory
        DropInfo(1053720, 1), // Darkness Chaser Suit
        DropInfo(1053721, 1), // Darkness Chaser Dress
        DropInfo(1073543, 1), // Darkness Chaser Shoes
        DropInfo(1073544, 1), // Darkness Chaser Boots
        DropInfo(1103340, 1), // Darkness Chaser Cape
        DropInfo(1703092, 1), // Darkness Chaser Weapon

        DropInfo(1012636, 1), // Dark Silence
        DropInfo(1103039, 1), // Black Shadow Cape
    )

    // Pyonta - Elements
    @JvmField
    val SSB_INFOS_8: Set<DropInfo> = Util.makeSet(
        // Black Scout Set
        DropInfo(1004797, 1), // Decorated Scout Beret
        DropInfo(1004798, 1), // Scout Ribbon Beret
        DropInfo(1050430, 1), // Black Boy Scout
        DropInfo(1051498, 1), // Black Girl Scout
        DropInfo(1073152, 1), // Black Scout Shoes
        DropInfo(1102936, 1), // Forest Whisper
        DropInfo(1702696, 1), // Silver Wolf

        // Soft Snow Set
        DropInfo(1005092, 1), // Soft Snow Hat
        DropInfo(1050481, 1), // Snow Blossom Coat [M]
        DropInfo(1051548, 1), // Snow Blossom Coat [F]
        DropInfo(1073258, 1), // Soft Snow Slippers
        DropInfo(1103074, 1), // First Snow
        DropInfo(1702810, 1), // Soft Snow

        // Heavenly Prayer Set
        DropInfo(1005236, 1), // Heavenly Prayer Hat
        DropInfo(1053353, 1), // Heavenly Prayer Outfit (F)
        DropInfo(1053354, 1), // Heavenly Prayer Outfit (M)
        DropInfo(1073310, 1), // Heavenly Prayer Shoes
        DropInfo(1103141, 1), // Heavenly Prayer Cape
        DropInfo(1702868, 1), // Heavenly Prayer Weapon

        // Necrotic Set
        DropInfo(1005260, 1), // Gilded Cap
        DropInfo(1005261, 1), // Glided Veil
        DropInfo(1050505, 1), // Necrotic [M]
        DropInfo(1051575, 1), // Necrotic [F]
        DropInfo(1070105, 1), // Necrotic Boots [M]
        DropInfo(1071121, 1), // Necrotic Shoes [F]
        DropInfo(1103148, 1), // Necrotic Flow
        DropInfo(1702876, 1), // Necrotic Whip

        // Cobalt Filigree Set
        DropInfo(1005277, 1), // Cobalt Filigree Comb
        DropInfo(1005278, 1), // Cobalt Filigree Pin
        DropInfo(1012680, 1), // Cobalt Filigree Face Accessory (F)
        DropInfo(1012681, 1), // Cobalt Filigree Face Accessory (M)
        DropInfo(1053379, 1), // Cobalt Filigree Outfit [F]
        DropInfo(1053380, 1), // Cobalt Filigree Outfit [M]
        DropInfo(1073326, 1), // Cobalt Filigree Mary Janes
        DropInfo(1073327, 1), // Cobalt Filigree Oxfords
        DropInfo(1103155, 1), // Cobalt Filigree Cape
        DropInfo(1702884, 1), // Cobalt Filigree

        // Blue Flame Hellion Set
        DropInfo(1005335, 1), // Blue Flame Hellion Hat
        DropInfo(1012686, 1), // Blue Flame Hellion Face Accessory
        DropInfo(1053422, 1), // Blue Flame Hellion Outfit
        DropInfo(1073347, 1), // Blue Flame Hellion Shoes
        DropInfo(1103181, 1), // Blue Flame Hellion Cape
        DropInfo(1702917, 1), // Blue Flame Whip

        // Cherry Blossom Set
        DropInfo(1005354, 1), // Cherry Blossom Candy Cap
        DropInfo(1053435, 1), // Cherry Blossom Rain Coat
        DropInfo(1073355, 1), // Cherry Blossom Boots
        DropInfo(1103185, 1), // Rain of Blossoms
        DropInfo(1702918, 1), // Cherry Blossom Umbrella

        // Master Shadow Set
        DropInfo(1000102, 1), // Flawlessness of the Night
        DropInfo(1001125, 1), // Gracefulness of the Night
        DropInfo(1005356, 1), // Infatuation Fragment
        DropInfo(1012689, 1), // Hollow Memories
        DropInfo(1050520, 1), // Lord of Shadows
        DropInfo(1051589, 1), // Castellan of Shadows
        DropInfo(1070111, 1), // Daybreak Advance
        DropInfo(1071127, 1), // Daybreak March
        DropInfo(1103187, 1), // Bond of Destiny
        DropInfo(1702919, 1), // Light of the Dawn

        // Exorcist Set
        DropInfo(1005418, 1), // Exorcist Hat
        DropInfo(1053493, 1), // Exorcist Outfit
        DropInfo(1073363, 1), // Exorcist Shoes
        DropInfo(1103220, 1), // Exorcist Cape
        DropInfo(1702955, 1), // Exorcist

        // Fire Elementalist Set
        DropInfo(1005458, 1), // Flame Crown
        DropInfo(1053516, 1), // Ignis
        DropInfo(1073402, 1), // Flame Walkers
        DropInfo(1103232, 1), // Flame Circle
        DropInfo(1702970, 1), // Ignite

        // Havoc Set
        DropInfo(1005393, 1), // Havoc Horns
        DropInfo(1053464, 1), // Havoc's Uniform
        DropInfo(1103210, 1), // Havoc Wings
        DropInfo(1702943, 1), // Havoc's Heavy Sword

        // Sailor's Song Set
        DropInfo(1005538, 1), // Sailor's Song Hat
        DropInfo(1053580, 1), // Sailor's Song Outfit [M]
        DropInfo(1053581, 1), // Sailor's Song Outfit [F]
        DropInfo(1073442, 1), // Sailor's Song Shoes
        DropInfo(1103254, 1), // Sailor's Song Cape
        DropInfo(1703001, 1), // Sailor's Song Weapon

        // Night Sky set
        DropInfo(1005831, 1), // Boon from a Twinkle Star
        DropInfo(1005832, 1), // Blessing from a Twinkle Star
        DropInfo(1012746, 1), // Twinkle Star Face Accessory
        DropInfo(1053746, 1), // Warm Starlight Outfit
        DropInfo(1053747, 1), // Graceful Starlight Dress
        DropInfo(1073559, 1), // Shining Star Shoes
        DropInfo(1073560, 1), // Glowing Star Shoes
        DropInfo(1703112, 1), // Guide of the Night Sky Weapon

        DropInfo(1053375, 1), // Blue Flame Magician Robe
        DropInfo(1103233, 1), // Mana Frenzy
        DropInfo(1115068, 1), // Frosty Cherry Blossom Chat Ring
        DropInfo(1115157, 1), // Snowy Cherry Blossom Label Ring
        DropInfo(1702875, 1), // Frostblade Weapon
        DropInfo(1702912, 1), // Demonic Sword
        DropInfo(1702980, 1), // Icy Seal
    )

    // Pyonta - Fairytale
    @JvmField
    val SSB_INFOS_9: Set<DropInfo> = Util.makeSet(
        // Toy Prince Set
        DropInfo(1003084, 1), // Royal Crown
        DropInfo(1052412, 1), // Toy Prince

        // Odette/Odile Sets
        DropInfo(1003951, 1), // Odette Tiara
        DropInfo(1003952, 1), // Odile Tiara
        DropInfo(1051374, 1), // Odette Tutu
        DropInfo(1051375, 1), // Odile Tutu
        DropInfo(1072857, 1), // Odette Ballet Slippers
        DropInfo(1072858, 1), // Odile Ballet Slippers

        // Wonder Kitty Set
        DropInfo(1004541, 1), // Tea Party Ribbon
        DropInfo(1050370, 1), // Mint Kitty Tea Party [M]
        DropInfo(1051439, 1), // Mint Kitty Tea Party [F]
        DropInfo(1073075, 1), // Mint Kitty Slippers
        DropInfo(1102836, 1), // Wonder Kitty
        DropInfo(1702595, 1), // Mint Kitty Tea Time

        // Mousy Bunny Set
        DropInfo(1004568, 1), // Mousy Bunny Hat
        DropInfo(1050372, 1), // Mousy Bunny Trousers
        DropInfo(1051441, 1), // Mousy Bunny Romper
        DropInfo(1073079, 1), // Mousy Bunny Jelly Flops
        DropInfo(1102844, 1), // Mousy Bunny Bouncy Buddies
        DropInfo(1702607, 1), // Cheese 'n' Carrots Stick

        // Just Kitten Set
        DropInfo(1004757, 1), // Cat in a Hat
        DropInfo(1012572, 1), // Little Kitten Face Accessory
        DropInfo(1053045, 1), // Kitty Overall (Male)
        DropInfo(1053046, 1), // Winged Kitty Dress (Female)
        DropInfo(1073145, 1), // Kitty Follower
        DropInfo(1082689, 1), // Paw Gloves
        DropInfo(1102927, 1), // Windy Paw Scarf

        // Strawberry Bon Bon Set
        DropInfo(1004774, 1), // Bunny Bon Bon
        DropInfo(1004775, 1), // Lace Berry
        DropInfo(1050424, 1), // Dot Bon Bon
        DropInfo(1051492, 1), // Dot Berry
        DropInfo(1073148, 1), // Berry Shoes
        DropInfo(1102928, 1), // Sweet Berry
        DropInfo(1702687, 1), // Strawberry Bon Bon

        // Alicorn Set
        DropInfo(1004872, 1), // Alicorn Hat
        DropInfo(1053114, 1), // Alicorn Costume
        DropInfo(1102973, 1), // Trace of the Alicorn

        // Feather Messenger Set
        DropInfo(1005003, 1), // Feather Messenger Hat
        DropInfo(1053219, 1), // Feather Messenger Outfit (F)
        DropInfo(1053220, 1), // Feather Messenger Outfit (M)
        DropInfo(1103037, 1), // Feather Messenger Cape
        DropInfo(1702784, 1), // Feather Messenger Weapon

        // Enchanting Aria Set
        DropInfo(1005043, 1), // Cat Diamond
        DropInfo(1050474, 1), // Tamino's Aria
        DropInfo(1051541, 1), // Pamina's Aria
        DropInfo(1070093, 1), // Music Stairs
        DropInfo(1071110, 1), // Music Stairs
        DropInfo(1103055, 1), // Magic Bandmaster
        DropInfo(1702795, 1), // Enchanting Flute

        // Homeless Cat Set
        DropInfo(1005139, 1), // Homeless Cat Hat
        DropInfo(1053301, 1), // Homeless Cat Outfit
        DropInfo(1073270, 1), // Homeless Cat Shoes
        DropInfo(1082728, 1), // Homeless Cat Gloves
        DropInfo(1103092, 1), // Homeless Cat Cape
        DropInfo(1702825, 1), // Homeless Cat Weapon

        // Delinquent Bear Set
        DropInfo(1005237, 1), // Delinquent Bear Hat
        DropInfo(1053355, 1), // Delinquent Bear Outfit
        DropInfo(1073312, 1), // Delinquent Bear Shoes
        DropInfo(1082731, 1), // Delinquent Bear Gloves

        // Little Star Cocoon Set
        DropInfo(1005254, 1), // Little Star Cocoon Hat
        DropInfo(1053367, 1), // Little Star Cocoon Outfit
        DropInfo(1073317, 1), // Little Star Cocoon Anklet
        DropInfo(1702874, 1), // Little Star Cocoon Weapon

        // Fox Fire Set
        DropInfo(1005352, 1), // Fox Fire Ears
        DropInfo(1012687, 1), // Fox Fire Grin
        DropInfo(1053434, 1), // Fox Fire Shirt
        DropInfo(1073354, 1), // Fox Fire Anklet
        DropInfo(1082741, 1), // Fox Fire Sweeping Sleeves
        DropInfo(1103183, 1), // Fox Fire Spectral Tail
        DropInfo(1702915, 1), // Fox Fire Familiar

        // Baby Bear Night Stroll Set
        DropInfo(1005412, 1), // Baby Bear Fedora
        DropInfo(1050531, 1), // Night Stroll Outfit [M]
        DropInfo(1051602, 1), // Night Stroll Outfit [F]
        DropInfo(1073362, 1), // Stompers
        DropInfo(1103219, 1), // Guardian Wings
        DropInfo(1702951, 1), // Baby Bear Night Stroll

        // Snowbunny Set
        DropInfo(1005416, 1), // Snowbunny Hat (M)
        DropInfo(1005417, 1), // Snowbunny Hat (F)
        DropInfo(1053491, 1), // Snowbunny Outfit (M)
        DropInfo(1053492, 1), // Snowbunny Outfit (F)
        DropInfo(1702954, 1), // Snowbunny

        // Circus Fantasy Set
        DropInfo(1005594, 1), // Blue Circus Hat
        DropInfo(1005595, 1), // Red Circus Hat
        DropInfo(1053625, 1), // Blue Circus Fantasy
        DropInfo(1053626, 1), // Red Circus Fantasy
        DropInfo(1073468, 1), // Circus Bell Shoes
        DropInfo(1103287, 1), // Glaring Lights
        DropInfo(1703030, 1), // Higher Ring

        // Mysterious Hat Shop Set
        DropInfo(1005922, 1), // Mysterious Hat
        DropInfo(1053801, 1), // Mysterious Owner
        DropInfo(1073605, 1), // Mysterious Walk
        DropInfo(1103401, 1), // Mysterious Town
        DropInfo(1703157, 1), // Mysterious Familiar


        DropInfo(1005502, 1), // Mouse Ear Headband

        DropInfo(1005924, 1), // Star Butterfly Witch Hat
        DropInfo(1005925, 1), // Star Jewel Witch Hat

    )

    // Innocence
    @JvmField
    val SSB_INFOS_10: Set<DropInfo> = Util.makeSet(
        // Penguin Set
        DropInfo(1000090, 1), // Penguin Hood [M]
        DropInfo(1001112, 1), // Penguin Hood [F]
        DropInfo(1050384, 1), // Penguin Doll Outfit [M]
        DropInfo(1051454, 1), // Penguin Doll Outfit [F]
        DropInfo(1080009, 1), // Penguin Gloves [M]
        DropInfo(1081015, 1), // Penguin Gloves [F]

        // Kiddy Crayon Set
        DropInfo(1005143, 1), // Kiddy Crayon Cap
        DropInfo(1050486, 1), // Lemon Wafer Coat [M]
        DropInfo(1051553, 1), // Lemon Wafer Coat [F]
        DropInfo(1073271, 1), // Kiddy Crayon Shoes
        DropInfo(1103094, 1), // Field of Flowers
        DropInfo(1702826, 1), // Kiddy Crayon

        // Little Darling Set
        DropInfo(1005151, 1), // Little Darling Beret
        DropInfo(1050488, 1), // Little Darling Outfit [M]
        DropInfo(1051555, 1), // Little Darling Outfit [F]
        DropInfo(1070099, 1), // Little Darling Shoes [M]
        DropInfo(1071116, 1), // Little Darling Shoes [F]

        // Lavender Melody Set
        DropInfo(1005319, 1), // Lavender Shearling Band
        DropInfo(1050514, 1), // Lavender Shearling Longcoat [M]
        DropInfo(1051584, 1), // Lavender Shearling Longcoat [F]
        DropInfo(1073335, 1), // Lavender Shearling Boots
        DropInfo(1103171, 1), // Lavender Melody
        DropInfo(1702901, 1), // Crystalline Wand

        // Maple Chic Sets
        DropInfo(1005430, 1), // Pink Bean Stylish Cap
        DropInfo(1005431, 1), // Yeti Stylish Cap
        DropInfo(1005432, 1), // Orange Mushroom Stylish Cap
        DropInfo(1005433, 1), // Slime Stylish Cap
        DropInfo(1005434, 1), // Pepe Stylish Cap
        DropInfo(1053499, 1), // Pink Bean Dungarees
        DropInfo(1053500, 1), // Yeti Dungarees
        DropInfo(1053501, 1), // Orange Mushroom Dungarees
        DropInfo(1053502, 1), // Slime Dungarees
        DropInfo(1053503, 1), // Pepe Dungarees
        DropInfo(1702958, 1), // Maple Bubbler

        // Backpack Outfits
        DropInfo(1053586, 1), // Pepe Backpack Outfit
        DropInfo(1053587, 1), // Pink Bean Backpack Outfit
        DropInfo(1053588, 1), // Slime Backpack Outfit
        DropInfo(1053589, 1), // Yeti Backpack Outfit
        DropInfo(1053590, 1), // Orange Mushroom Backpack Outfit

        // Nero/Lily Sets
        DropInfo(1005562, 1), // Nero Bucket Hat
        DropInfo(1005563, 1), // Lily Bucket Hat
        DropInfo(1053593, 1), // Nero Print Overfit Outfit
        DropInfo(1053594, 1), // Lily Print Overfit Outfit

        // Sweet Letter Set
        DropInfo(1005787, 1), // Sweet Letter Hat
        DropInfo(1050585, 1), // Sweet Letter Boy
        DropInfo(1051658, 1), // Sweet Letter Girl
        DropInfo(1005788, 1), // Sweet Letter Ribbon
        DropInfo(1073537, 1), // Sweet Letter Loafers
        DropInfo(1103337, 1), // Sweet Letter Ink
        DropInfo(1115222, 1), // Sweet Letter Chat Ring
        DropInfo(1115324, 1), // Sweet Letter Label Ring
        DropInfo(1703087, 1), // Sweet Letter Fountain Pen

        // Arbiter of Justice Set
        DropInfo(1005795, 1), // Arbiter of Justice Hat
        DropInfo(1053716, 1), // Arbiter of Justice Suit
        DropInfo(1053717, 1), // Arbiter of Justice Dress
        DropInfo(1073541, 1), // Arbiter of Justice Shoes
        DropInfo(1073542, 1), // Arbiter of Justice Flats
        DropInfo(1103339, 1), // Arbiter of Justice Cape
        DropInfo(1703091, 1), // Arbiter of Justice Weapon

        // Spring Breeze Set
        DropInfo(1005803, 1), // Heartbeat Ribbon
        DropInfo(1005804, 1), // Heart-pounding Hat
        DropInfo(1050587, 1), // Spring Breeze Picnic
        DropInfo(1051660, 1), // Spring Breeze Walk
        DropInfo(1073545, 1), // Spring Breeze Sneakers
        DropInfo(1703095, 1), // Spring Pinwheel

        // Master Destiny Set
        DropInfo(1000118, 1), // Ramun of the Night
        DropInfo(1001143, 1), // Rariel of the Night
        DropInfo(1005835, 1), // Eternal Oath
        DropInfo(1012747, 1), // Encountered Fate
        DropInfo(1050594, 1), // Fated Judge
        DropInfo(1051668, 1), // Fated Executioner
        DropInfo(1070120, 1), // Residing Eternity
        DropInfo(1071136, 1), // Wandering Eternity
        DropInfo(1103357, 1), // Eternal Orbit
        DropInfo(1703115, 1), // Fated Destiny

        // Toy Box Set
        DropInfo(1005876, 1), // Toy Propeller
        DropInfo(1050601, 1), // Toy Time
        DropInfo(1051674, 1), // Toy Memory
        DropInfo(1070122, 1), // Toy Loafers
        DropInfo(1071138, 1), // Toy Shoes
        DropInfo(1103379, 1), // Toy Keyring
        DropInfo(1703133, 1), // Toy Wand
        DropInfo(1005877, 1), // Hand Knitted Hairpin
        DropInfo(1005878, 1), // Hand Knitted Hair Clip


        DropInfo(1103347, 1), // Sweet Penguins
        DropInfo(1103382, 1), // Four Kids Balloon
        DropInfo(1115226, 1), // Lara Chat Ring
        DropInfo(1115233, 1), // Destiny Chat Ring
        DropInfo(1115328, 1), // Lara Label Ring
        DropInfo(1115334, 1), // Destiny Label Ring

        DropInfo(1702859, 1), // Lotus's Lovey Doll
        DropInfo(1703099, 1), // Sweet Penguin Ice
        DropInfo(1703100, 1), // Refreshing Penguin Ice
        DropInfo(1703113, 1), // Little Bell
    )

    // Light
    @JvmField
    val SSB_INFOS_15: Set<DropInfo> = Util.makeSet(
        // Child of God Set
        DropInfo(1003953, 1), // Rhinne Luster
        DropInfo(1050298, 1), // Alpha Seraphim
        DropInfo(1051365, 1), // Beta Seraphim
        DropInfo(1072859, 1), // Cobalt Zero Shoes
        DropInfo(1102616, 1), // Lapis's Spirit
        DropInfo(1102617, 1), // Lazuli's Spirit
        DropInfo(1702453, 1), // Astral Bolt

        // Gatekeeper Set
        DropInfo(1004930, 1), // Gatekeeper Top Hat
        DropInfo(1053143, 1), // Gatekeeper Tailcoat
        DropInfo(1073202, 1), // Gatekeeper Boots
        DropInfo(1103002, 1), // Gatekeeper Gate

        // Candy Angel Set
        DropInfo(1005166, 1), // Candy Tiara
        DropInfo(1050491, 1), // Candy Darling [M]
        DropInfo(1051559, 1), // Candy Darling [F]
        DropInfo(1073280, 1), // Candy Shoes
        DropInfo(1103101, 1), // Cotton Candy Wings
        DropInfo(1702837, 1), // Candy Angel

        // Starry Light Set
        DropInfo(1005336, 1), // Starry Light Fascinator
        DropInfo(1005337, 1), // Starry Light Topper
        DropInfo(1053423, 1), // Starry Light Gown
        DropInfo(1053424, 1), // Starry Light Suit
        DropInfo(1073348, 1), // Starry Light Wedges
        DropInfo(1073349, 1), // Starry Light Boots
        DropInfo(1103182, 1), // Starry Light Cape
        DropInfo(1702913, 1), // Starry Light Weapon

        // Master Star Messenger Set
        DropInfo(1000108, 1), // Night Gentle Breeze
        DropInfo(1001131, 1), // Night Glimmering Ripple
        DropInfo(1005495, 1), // Message from the Stars
        DropInfo(1050542, 1), // Dream Guide
        DropInfo(1051613, 1), // Dream Courier
        DropInfo(1073425, 1), // Starlit Walk
        DropInfo(1103241, 1), // Light's Blessing
        DropInfo(1702976, 1), // Star Messenger

        // Bladeweaver Set
        DropInfo(1005565, 1), // Bladeweaver's Brooch
        DropInfo(1053600, 1), // Bladeweaver's Robe
        DropInfo(1073456, 1), // Bladeweaver's Shoes
        DropInfo(1103267, 1), // Bladeweaver's Aura
        DropInfo(1703015, 1), // Bladeweaver's Sword

        // Jump to the Galaxy! Set
        DropInfo(1005583, 1), // Jump to the Galaxy! Hat
        DropInfo(1005584, 1), // Jump to the Galaxy! Beanie
        DropInfo(1032320, 1), // Glittering Star Piercing
        DropInfo(1032321, 1), // Glistening Star Drop Earring
        DropInfo(1053615, 1), // Jump to the Galaxy! Pants
        DropInfo(1053616, 1), // Jump to the Galaxy! Skirt

        // Restricted Library Set
        DropInfo(1005712, 1), // Profound Intelligence
        DropInfo(1005713, 1), // Lofty Intelligence
        DropInfo(1050576, 1), // Descendant of the Library
        DropInfo(1051648, 1), // Successor of the Library
        DropInfo(1073515, 1), // Secret Guidance
        DropInfo(1103319, 1), // Library's Calling
        DropInfo(1703067, 1), // Old Secret

        // Enchanting Music Box Set
        DropInfo(1005764, 1), // Enchanting Melody
        DropInfo(1050582, 1), // Enchanting Estelle
        DropInfo(1051655, 1), // Enchanting Etoile
        DropInfo(1073531, 1), // Enchanting Scale
        DropInfo(1103330, 1), // Clockwork Magic
        DropInfo(1703080, 1), // Music Box Key

        // Dreamcatcher Set
        DropInfo(1005765, 1), // Fleeting Dream
        DropInfo(1053695, 1), // Loure Dream
        DropInfo(1073532, 1), // Lunar Reverie
        DropInfo(1103331, 1), // Dreamcatcher
        DropInfo(1703081, 1), // Dreamy Star Wand

        // Light of Salvation Set
        DropInfo(1005854, 1), // Kensei's Will
        DropInfo(1005855, 1), // Kensei's Mission
        DropInfo(1053759, 1), // Noble Savior
        DropInfo(1053760, 1), // Royal Savior
        DropInfo(1073573, 1), // Holy Steps
        DropInfo(1073574, 1), // Noble Steps
        DropInfo(1103368, 1), // Light of Salvation

        // Magician of the Sacred Forest Set
        DropInfo(1005862, 1), // Expansive Knowledge
        DropInfo(1053762, 1), // Magical Robe
        DropInfo(1053763, 1), // Magical Dress
        DropInfo(1103371, 1), // Blessing of the Sacred Forest
        DropInfo(1115229, 1), // Magician of the Sacred Forest Chat Ring
        DropInfo(1115331, 1), // Magician of the Sacred Forest Label Ring
        DropInfo(1703124, 1), // Product of Knowledge

        // Ghost Wizard Set
        DropInfo(1005896, 1), // Ghost Wizard Hat
        DropInfo(1053790, 1), // Simple Little Ghost Wizard Robe
        DropInfo(1053791, 1), // Ribbon Little Ghost Wizard Robe


        DropInfo(1053728, 1), // Transparent Pants
        DropInfo(1053729, 1), // Transparent Skirt
    )

    // Mechanical
    @JvmField
    val SSB_INFOS_12: Set<DropInfo> = Util.makeSet(
        // Battle Mage Set
        DropInfo(1003136, 1), // Battle Mage Goggles
        DropInfo(1052290, 1), // Battle Mage Suit
        DropInfo(1072461, 1), // Battle Mage Boots
        DropInfo(1082282, 1), // Battle Mage Gloves
        DropInfo(1102255, 1), // Battle Mage Cape
        DropInfo(1702287, 1), // Battle Mage Staff

        // Wild Hunter Set
        DropInfo(1003135, 1), // Wild Hunter's Hat
        DropInfo(1052289, 1), // Wild Hunter Suit
        DropInfo(1072462, 1), // Wild Hunter Boots
        DropInfo(1102254, 1), // Wild Hunter Cape
        DropInfo(1702288, 1), // Wild Hunter Crossbow

        // Black Heaven Package
        DropInfo(1004528, 1), // Silver Lotus Wig
        DropInfo(1012528, 1), // Boss Lotus Eyes
        DropInfo(1052941, 1), // Dark Lotus Uniform
        DropInfo(1102832, 1), // Machine Cape

        // Kinesis Set
        DropInfo(1000088, 1), // Kinesis Wig [M]
        DropInfo(1001110, 1), // Kinesis Wig [F]
        DropInfo(1012544, 1), // Culnesis
        DropInfo(1050380, 1), // Kinesis Uniform [M]
        DropInfo(1051450, 1), // Kinesis Uniform [F]
        DropInfo(1073084, 1), // Kinesis Shoes
        DropInfo(1102848, 1), // Gravity
        DropInfo(1702620, 1), // Mystery Dice

        // Master Time Set
        DropInfo(1004591, 1), // White Time
        DropInfo(1004592, 1), // Black Time
        DropInfo(1050385, 1), // Time Getup
        DropInfo(1051455, 1), // Time Cantabile
        DropInfo(1070071, 1), // Mr. Time Shoes
        DropInfo(1071088, 1), // Ms. Time Shoes
        DropInfo(1102858, 1), // Eternal Clockwork
        DropInfo(1702624, 1), // Master Time

        // Blaster Set
        DropInfo(1004803, 1), // Blaster Hat [M]
        DropInfo(1004804, 1), // Blaster Hat [F]
        DropInfo(1053056, 1), // Blaster Outfit [M]
        DropInfo(1053057, 1), // Blaster Outfit [F]
        DropInfo(1073153, 1), // Blaster Shoes [M]
        DropInfo(1073154, 1), // Blaster Shoes [F]
        DropInfo(1702698, 1), // Blaster Weapon

        // Maple Galaxy Set
        DropInfo(1004974, 1), // Maple Galaxy Helmet
        DropInfo(1053187, 1), // Maple Galaxy Space Suit
        DropInfo(1103022, 1), // Maple Galaxy Cape
        DropInfo(1702769, 1), // Maple Galaxy Laser Gun

        // Maple Blitzer Strategist Set
        DropInfo(1005122, 1), // Maple Blitzer Strategist Cap
        DropInfo(1050485, 1), // Maple Blitzer Strategist Uniform [M]
        DropInfo(1051552, 1), // Maple Blitzer Strategist Uniform [F]
        DropInfo(1702823, 1), // Maple Blitzer Strategist Deck

        // Clockwork Knight Set
        DropInfo(1005184, 1), // Elite Knight Hat
        DropInfo(1005185, 1), // Guardian Knight Hat
        DropInfo(1050492, 1), // Clockwork Knight Ensemble [M]
        DropInfo(1051560, 1), // Clockwork Knight Ensemble [F]
        DropInfo(1073290, 1), // Clockwork Knight Shoes
        DropInfo(1103114, 1), // Clockwork Wings
        DropInfo(1115065, 1), // Clockwork Knight Chat Ring
        DropInfo(1115154, 1), // Clockwork Knight Label Ring
        DropInfo(1702844, 1), // Antoine Pocket Watch

        // Survival Battle Set
        DropInfo(1005523, 1), // Battle Suit Type A Hoodie
        DropInfo(1005524, 1), // Battle Suit Type B Beanie
        DropInfo(1053568, 1), // Battle Suit Type A (M)
        DropInfo(1053569, 1), // Battle Suit Type B (F)
        DropInfo(1082747, 1), // Survival Battle Gloves
        DropInfo(1103248, 1), // Spare Battle Gun
        DropInfo(1702991, 1), // Survival Battle Gun

        // Destroyer H-018 Set
        DropInfo(1005736, 1), // Destroyer H-018 Hat
        DropInfo(1053688, 1), // Destroyer H-018 Outfit
        DropInfo(1073524, 1), // Destroyer H-018 Shoes
        DropInfo(1103327, 1), // Destroyer H-018 Cape
        DropInfo(1115220, 1), // Destroyer H-018 Chat Ring
        DropInfo(1115321, 1), // Destroyer H-018 Label Ring
        DropInfo(1703076, 1), // Destroyer H-018 Weapon

        // Pop Idol Set
        DropInfo(1005829, 1), // Neon Purple Cat Ear Headset
        DropInfo(1005830, 1), // Neon Pink Cat Ear Headset
        DropInfo(1022307, 1), // Purple Tinted Shade
        DropInfo(1022308, 1), // Pink Tinted Shade
        DropInfo(1053744, 1), // Star Point Purple Outfit
        DropInfo(1053745, 1), // Heart Point Pink Outfit
        DropInfo(1073557, 1), // Purple Star Sneakers
        DropInfo(1073558, 1), // Pink Star Sneakers
        DropInfo(1103354, 1), // Reliable Helper
        DropInfo(1703111, 1), // Pop Idol Microphone

        DropInfo(1004973, 1), // Steely Meow Helmet
        DropInfo(1005513, 1), // Wave's Headphone
        DropInfo(1702859, 1), // Lotus's Lovey Doll
        DropInfo(1702963, 1), // Wave's Glowstick
        DropInfo(1702964, 1), // Holo-Matrix Sword
    )

    // Pyonta - Memes
    @JvmField
    val SSB_INFOS_13: Set<DropInfo> = Util.makeSet(
        // Snowman Set
        DropInfo(1002479, 1), // Snowman Mask
        DropInfo(1052046, 1), // Snowman Costume
        DropInfo(1082155, 1), // Snowman Gloves

        // Noob Set
        DropInfo(1002824, 1), // Noob Hat
        DropInfo(1052170, 1), // Noob Overall

        // Dino Sets
        // Dinofrog Set:
        DropInfo(1004384, 1), // Dinofrog Hat
        DropInfo(1052865, 1), // Dinofrog Outfit
        DropInfo(1073019, 1), // Dinofrog Shoes
        DropInfo(1082634, 1), // Dinofrog Gloves
        DropInfo(1702746, 1), // Dinofrog

        // Purple Dinosaur Set:
        DropInfo(1003803, 1), // Purple Dinosaur Hat
        DropInfo(1052595, 1), // Purple Dinosaur Onesie
        DropInfo(1072803, 1), // Purple Dinosaur Shoes
        DropInfo(1082519, 1), // Purple Dinosaur Gloves

        // Mellow/Sunny Dino:
        DropInfo(1005001, 1), // Mellow Dino Head Wrap
        DropInfo(1005002, 1), // Sunny Dino Head Wrap
        DropInfo(1053215, 1), // Mellow Dino Suit
        DropInfo(1053216, 1), // Sunny Dino Suit

        // Harp Seal Doll Set
        DropInfo(1003776, 1), // Harp Seal Mask
        DropInfo(1052587, 1), // Harp Seal Doll Outfit
        DropInfo(1082493, 1), // Harp Seal Doll Gloves

        // Chicken Set
        DropInfo(1003965, 1), // Chicken Hataroo
        DropInfo(1052661, 1), // Chicken Coataroo
        DropInfo(1082549, 1), // Chicken Glovaroo
        DropInfo(1702461, 1), // Chicky-Chicky Boom

        // Shark Bite Set
        DropInfo(1004756, 1), // Shark Hoodie
        DropInfo(1053040, 1), // Shark Bodysuit
        DropInfo(1073144, 1), // Shark Bite Shoes
        DropInfo(1102926, 1), // Shark Cape

        // Dango Set
        DropInfo(1004961, 1), // Dango Set Hat
        DropInfo(1053180, 1), // Dango Set Outfit

        // Mustachio Set
        DropInfo(1004966, 1), // Mustachioed Bowler
        DropInfo(1004967, 1), // Mustachioed Ballcap
        DropInfo(1050462, 1), // Spaceyman
        DropInfo(1051529, 1), // Spaceywoman
        DropInfo(1115042, 1), // Mustache Chat Ring
        DropInfo(1115131, 1), // Mustahce Label Ring
        DropInfo(1702767, 1), // Mustachio on a Stick

        // Crispy Fried Set
        DropInfo(1005061, 1), // Crispy Fried Hat
        DropInfo(1053511, 1), // Crispy Fried Outfit

        // Eggplant Set
        DropInfo(1005041, 1), // Eggplant Top
        DropInfo(1053239, 1), // Aspiring Aubergine
        DropInfo(1702793, 1), // Eggplant of Doom

        // Dark Furrytail Set
        DropInfo(1005381, 1), // Dark Furrytail Cat's Ears
        DropInfo(1012695, 1), // Dark Furrytail Cat's Eye Makeup (M)
        DropInfo(1012696, 1), // Dark Furrytail Cat's Eye Makeup (F)
        DropInfo(1053457, 1), // Dark Furrytail Fur-Trimmed Outfit (M)
        DropInfo(1053458, 1), // Dark Furrytail Fur-Trimmed Outfit (F)
        DropInfo(1073370, 1), // Dark Furrytail Cuff (M)
        DropInfo(1073371, 1), // Dark Furrytail Cuff (F)
        DropInfo(1103206, 1), // Dark Furrytail Guardian Cat
        DropInfo(1702940, 1), // Dark Furrytail Cat's Paw

        // Fish Pastry Set
        DropInfo(1005660, 1), // Giant Fish Pastry
        DropInfo(1012730, 1), // Nom Nom Fish Pastry
        DropInfo(1053644, 1), // Fish Pastry Bag
        DropInfo(1703053, 1), // Red Bean Fish Pastry

        // Donut Set
        DropInfo(1005815, 1), // Round Donut Headband
        DropInfo(1005816, 1), // Hole Donut Headband
        DropInfo(1053725, 1), // Donut Shopping Bag
        DropInfo(1103346, 1), // Donut Party
        DropInfo(1703098, 1), // Pink Hole Donut

        DropInfo(1004169, 1), // Fried Egg Head
        DropInfo(1004589, 1), // Jay's Sterilized Kitty Eye Patch
        DropInfo(1005140, 1), // Flower Ribbon Headband
        DropInfo(1005158, 1), // Catty Will
        DropInfo(1005159, 1), // Catty Magnus
        DropInfo(1005160, 1), // Catty Arkarium
        DropInfo(1005161, 1), // Catty Von Leon
        DropInfo(1005162, 1), // Catty Hilla
        DropInfo(1012579, 1), // Pouty Face
        DropInfo(1012607, 1), // >:3
        DropInfo(1012624, 1), // Round Pucker Face
        DropInfo(1012649, 1), // So Angry
        DropInfo(1012651, 1), // Teared Up
        DropInfo(1012653, 1), // Topsy-turvy Face
        DropInfo(1012662, 1), // Ushishishi Face Accessory
        DropInfo(1012685, 1), // Stubborn Face
        DropInfo(1012716, 1), // Pouty >:3
        DropInfo(1012739, 1), // Round-Eyed Face Accessory
        DropInfo(1022267, 1), // Personal Info Protection Stick
        DropInfo(1022283, 1), // Street Smart Sunglasses
        DropInfo(1022288, 1), // Heartthrob Eyepatch
        DropInfo(1053085, 1), // Black Cube Outfit
        DropInfo(1053103, 1), // Red Cube Outfit
        DropInfo(1102961, 1), // Alert! Alert!
        DropInfo(1702627, 1), // Sakura Sword
        DropInfo(1702729, 1), // Deep-fried Drumstick
        DropInfo(1702835, 1), // Uglee
    )

    // Pyonta - Modern
    @JvmField
    val SSB_INFOS_14: Set<DropInfo> = Util.makeSet(
        // Concert Muse Set
        DropInfo(1004716, 1), // Concert Muse Tiara
        DropInfo(1012567, 1), // Touched Tears
        DropInfo(1050422, 1), // Concert Muse (Tenor)
        DropInfo(1051490, 1), // Concert Muse (Soprano)
        DropInfo(1070078, 1), // Concert Muse Shoes
        DropInfo(1071095, 1), // Concert Muse Heels
        DropInfo(1102915, 1), // Concert Muse
        DropInfo(1702676, 1), // Muse Crystal

        // Skater Love Set
        DropInfo(1004947, 1), // Smiley Skater Lid
        DropInfo(1004948, 1), // Silky Skater Band
        DropInfo(1050454, 1), // Skater Fanboy
        DropInfo(1051521, 1), // Skater Fangirl
        DropInfo(1073212, 1), // Retro Roller Skates
        DropInfo(1103010, 1), // Skater Love Cape
        DropInfo(1702755, 1), // Sweet Baguette

        // Master of Hearts Set
        DropInfo(1005035, 1), // Suit Heart Hair Clip
        DropInfo(1050471, 1), // Suit Heart Outfit [M]
        DropInfo(1051538, 1), // Suit Heart Outfit [F]
        DropInfo(1702791, 1), // Master of Hearts

        // Jailbird Set
        DropInfo(1005167, 1), // Jailbird Cap
        DropInfo(1053315, 1), // Jailbird Uniform
        DropInfo(1073282, 1), // Ball and Chain
        DropInfo(1702838, 1), // Jailbreak Spoon

        // Ballpark Buddy Set
        DropInfo(1005186, 1), // Ballpark Buddies Hat
        DropInfo(1050493, 1), // Ballpark Buddy Uniform [M]
        DropInfo(1051561, 1), // Ballpark Buddy Uniform [F]
        DropInfo(1073291, 1), // Buddy Sneakers
        DropInfo(1702845, 1), // Your Good Side

        // Rabble Rouser Set
        DropInfo(1053217, 1), // Rabble Rouser Outfit (F)
        DropInfo(1053218, 1), // Rabble Rouser Outfit (M)
        DropInfo(1702849, 1), // Rabble Rouser Weapon

        // Secret Passport Set
        DropInfo(1005409, 1), // Black Bucket Hat
        DropInfo(1005410, 1), // White Bucket Hat
        DropInfo(1012702, 1), // Black Idol Mask
        DropInfo(1012703, 1), // White Idol Mask
        DropInfo(1053447, 1), // Sporty Outfit
        DropInfo(1702950, 1), // Secret Passport

        // Checkmate Set
        DropInfo(1005477, 1), // Checkmate Cap
        DropInfo(1005478, 1), // Checkmate Jewel
        DropInfo(1050538, 1), // Checkmate King
        DropInfo(1051609, 1), // Checkmate Queen
        DropInfo(1073415, 1), // Checkmate Shoes
        DropInfo(1103235, 1), // Outta Time
        DropInfo(1702973, 1), // Chess Master's Heart

        // Pure/Noble Dignity Sets
        DropInfo(1005597, 1), // Black Clover
        DropInfo(1005598, 1), // Black Lace
        DropInfo(1050560, 1), // Pure Dignity
        DropInfo(1051632, 1), // Noble Dignity
        DropInfo(1073466, 1), // Dignity Shoes
        DropInfo(1073467, 1), // Dignity Dress Shoes
        DropInfo(1703031, 1), // Mansion Dignity

        // Master Tailor Set
        DropInfo(1005633, 1), // Magical Star Button
        DropInfo(1050568, 1), // Master Tailor
        DropInfo(1051640, 1), // Master Seamstress
        DropInfo(1073486, 1), // Tailor's Shoes
        DropInfo(1103300, 1), // Tailor's Treasures
        DropInfo(1703046, 1), // Tailor's Tools

        // Agent Black Cat Set
        DropInfo(1005786, 1), // Black Cat Goggles
        DropInfo(1053709, 1), // Black Cat Uniform
        DropInfo(1073536, 1), // Black Cat Shoes
        DropInfo(1103336, 1), // Black Cat Cross Bag
        DropInfo(1703086, 1), // Mascot Blanc

        // Influencer Set
        DropInfo(1005824, 1), // Shining Influencer
        DropInfo(1005825, 1), // Fresh Influencer
        DropInfo(1050592, 1), // Influencer Training Outfit
        DropInfo(1051665, 1), // Influencer Loose-top Training Outfit
        DropInfo(1073555, 1), // Influencer Running Shoes

        DropInfo(1005388, 1), // Plain White Cap
        DropInfo(1005421, 1), // Sporty Black Band
        DropInfo(1005422, 1), // Sporty Striped Band
        DropInfo(1005423, 1), // Sporty White Band
        DropInfo(1005636, 1), // Afternoon Strolling Hat
        DropInfo(1005661, 1), // Knitted Ribbon
        DropInfo(1012557, 1), // Nom Nom Oz
        DropInfo(1012635, 1), // Teeth Brushing Time
        DropInfo(1012673, 1), // Strawberry Glow
        DropInfo(1022285, 1), // Round Glasses
        DropInfo(1022292, 1), // Lovely Round Glasses
        DropInfo(1032255, 1), // White Earphones
        DropInfo(1053642, 1), // Brown Star-Sweater
        DropInfo(1053643, 1), // Navy Star Sweater
        DropInfo(1073492, 1), // Knit Star Boots
        DropInfo(1102820, 1), // Hazy Night Tassel
        DropInfo(1702585, 1), // Universal Transparent Weapon
    )

    // Pyonta - Nostalgic
    @JvmField
    val SSB_INFOS_5: Set<DropInfo> = Util.makeSet(
        // Magic Star Set
        DropInfo(1003548, 1), // Aerial Mystic Black Silk Hat
        DropInfo(1003549, 1), // Aerial Mystic Black Silk Ribbon
        DropInfo(1012437, 1), // Palm Print Mask
        DropInfo(1050234, 1), // Magic Star Suit
        DropInfo(1051284, 1), // Magic Star Dress
        DropInfo(1102420, 1), // Magic Star Cape
        DropInfo(1702357, 1), // Starfall Magic Square

        // Kerning Technical High Set
        DropInfo(1052601, 1), // Kerning Technical High Uniform
        DropInfo(1072809, 1), // Kerning Technical High Shoes

        // Salamander Set
        DropInfo(1003892, 1), // Leaf Diamond
        DropInfo(1050285, 1), // Thermidor [M]
        DropInfo(1051352, 1), // Thermidor [F]
        DropInfo(1072831, 1), // Flame Boots
        DropInfo(1102583, 1), // Baby Dragon Pobi
        DropInfo(1702433, 1), // Salamander

        // Powder Set
        DropInfo(1003971, 1), // Powder Fedora
        DropInfo(1003972, 1), // Powder Lace Band
        DropInfo(1050302, 1), // Powder Butler's Digs (M)
        DropInfo(1051369, 1), // Powder Maid's Getup (F)
        DropInfo(1072868, 1), // Powder Flats
        DropInfo(1102621, 1), // Nagging Megaphone
        DropInfo(1702464, 1), // Sparkling Buddy

        // Dark Devil Set
        DropInfo(1004000, 1), // Dark Devil Hat
        DropInfo(1052674, 1), // Dark Devil Outfit
        DropInfo(1072877, 1), // Dark Devil Shoes
        DropInfo(1082560, 1), // Dark Devil Gloves
        DropInfo(1702471, 1), // Dark Devil Weapon

        // Hoi Poi Rainbow Set
        DropInfo(1004479, 1), // Hoi Poi Hat
        DropInfo(1012534, 1), // Rainbow Face Paint
        DropInfo(1042319, 1), // Hoi Poi T-shirt
        DropInfo(1062207, 1), // Hoi Poi Shorts
        DropInfo(1072934, 1), // Rainbow Sneakers
        DropInfo(1082588, 1), // Rainbow Marbles
        DropInfo(1702523, 1), // Sunny Day Rainbow

        // Melody Set
        DropInfo(1004192, 1), // Do-re-mi Headphone
        DropInfo(1050335, 1), // Melody Boy
        DropInfo(1051405, 1), // Melody Girl
        DropInfo(1072943, 1), // Humming Shoes
        DropInfo(1102706, 1), // Melodic Aurora
        DropInfo(1702528, 1), // Xylophone Melody

        // Invincible Cheerleader Set
        DropInfo(1004327, 1), // Starry Headband
        DropInfo(1050346, 1), // Cheer Uniform [M]
        DropInfo(1051415, 1), // Cheer Uniform [F]
        DropInfo(1073011, 1), // Cheerleader Shoes
        DropInfo(1102758, 1), // Victory Wings
        DropInfo(1702549, 1), // Pom-pom Power

        // Medical Halloween Sets
        DropInfo(1000079, 1), // Mad Doctor Bolt
        DropInfo(1001100, 1), // Ribbon Angel Cap
        DropInfo(1050351, 1), // Mad Doctor Gown
        DropInfo(1051420, 1), // Ribbon Angel Uniform
        DropInfo(1070064, 1), // Mad Doctor Boots
        DropInfo(1071080, 1), // Ribbon Angel Shoes
        DropInfo(1100004, 1), // Mad Doctor Stethoscope
        DropInfo(1101000, 1), // Ribbon Angel Syringe
        DropInfo(1702553, 1), // Dangerous Medicine Bottle

        // Master Death Set
        DropInfo(1004450, 1), // Cross Wing Hair Pin
        DropInfo(1050356, 1), // Gothic Boys Uniform
        DropInfo(1051426, 1), // Gothic Girls Uniform
        DropInfo(1073041, 1), // Black Forte Boots
        DropInfo(1102809, 1), // Death Waltz Cloak
        DropInfo(1702565, 1), // Death's Scythe

        // Pixel Set
        DropInfo(1005361, 1), // Pixel Helm
        DropInfo(1053436, 1), // Pixel Armor
        DropInfo(1103191, 1), // Pixel Cape
        DropInfo(1702923, 1), // Pixel Sword

        // Monochrome Movie Set
        DropInfo(1005534, 1), // Monochrome Movie Hat
        DropInfo(1012718, 1), // Monochrome Movie Mustache
        DropInfo(1053575, 1), // Monochrome Movie Protagonist
        DropInfo(1073439, 1), // Monochrome Movie Shoes
        DropInfo(1103251, 1), // Monochrome Movie
        DropInfo(1702998, 1), // Monochrome Movie Cane

        // Memories of Lith Harbor Set
        DropInfo(1005838, 1), // Blooming Ocean
        DropInfo(1050596, 1), // Blue Beachwave
        DropInfo(1051670, 1), // Blue Oceanwave
        DropInfo(1073564, 1), // Excited Beginning
        DropInfo(1103359, 1), // Blooming Bubble
        DropInfo(1703117, 1), // Pearl-colored Memory

        DropInfo(1002975, 1), // Aviator Pilot Goggles
        DropInfo(1042349, 1), // All About Black
        DropInfo(1050232, 1), // Chamomile Tea Time
        DropInfo(1051282, 1), // Rosemary Tea Dress
        DropInfo(1052047, 1), // Black Snowboard Overall
        DropInfo(1052048, 1), // Brown Snowboard Overall
        DropInfo(1052199, 1), // Blade Overall
        DropInfo(1052601, 1), // Kerning Technical High Uniform
        DropInfo(1052671, 1), // Oversized Oxford
        DropInfo(1062032, 1), // Cargo Pants
        DropInfo(1072809, 1), // Kerning Technical High Shoes
        DropInfo(1102221, 1), // Pluto Flame Cape
        DropInfo(1102232, 1), // Celestial Star
        DropInfo(1102301, 1), // Traveler's Cape
        DropInfo(1112135, 1), // Ink-and-Wash Painting Name Tag Ring
        DropInfo(1112238, 1), // Ink-and-Wash Thought Bubble Ring
        DropInfo(1702266, 1), // Sunshine Pan
    )

    // Pyonta - Oriental
    @JvmField
    val SSB_INFOS_16: Set<DropInfo> = Util.makeSet(
        // White Night Set
        DropInfo(1004890, 1), // White Night Horns
        DropInfo(1012609, 1), // White Night Tattoo
        DropInfo(1053125, 1), // White Night Outfit
        DropInfo(1073188, 1), // White Night Sandals
        DropInfo(1102984, 1), // White Night Cape

        // Diamond Brilliance Set
        DropInfo(1004965, 1), // Apricot Bloom
        DropInfo(1050461, 1), // Aqua Phoenix Robe
        DropInfo(1051528, 1), // Aqua Phoenix Dress
        DropInfo(1070089, 1), // Light as a Feather
        DropInfo(1071106, 1), // Swift as a Bird
        DropInfo(1103018, 1), // Water Dance
        DropInfo(1702766, 1), // Diamond Brilliance

        // Shadow Tactician Set
        DropInfo(1005020, 1), // Shadow Tactician Hat
        DropInfo(1053227, 1), // Shadow Tactician Outfit
        DropInfo(1073242, 1), // Shadow Tactician Shoes
        DropInfo(1103046, 1), // Shadow Tactician Cape
        DropInfo(1702787, 1), // Shadow Tactician Weapon

        // Plum Blossom Set
        DropInfo(1005110, 1), // Plum Blossom Petals
        DropInfo(1005111, 1), // Plum Blossom Bonnet
        DropInfo(1050484, 1), // Plum Blossom Robe
        DropInfo(1051551, 1), // Plum Blossom Dress
        DropInfo(1070097, 1), // Flowery Path [M]
        DropInfo(1071114, 1), // Flowery Path [F]
        DropInfo(1103079, 1), // Plum Blossom Perfume Pouch
        DropInfo(1702815, 1), // Plum Blossom

        // Audience with the Empress Set
        DropInfo(1005243, 1), // Shinsoo's Light
        DropInfo(1005244, 1), // Empress's Light
        DropInfo(1050503, 1), // Shinsoo's Descent
        DropInfo(1051573, 1), // Audience with the Empress
        DropInfo(1070103, 1), // Shinsoo's Steps
        DropInfo(1071120, 1), // Empress's Steps
        DropInfo(1103144, 1), // Fairy Tale Ballad
        DropInfo(1702870, 1), // Imperial Honor

        // Romantic Vagabond Set
        DropInfo(1005262, 1), // Romantic Vagabond
        DropInfo(1012675, 1), // White Moon
        DropInfo(1012676, 1), // Black Moon
        DropInfo(1050506, 1), // Romantic Warrior [M]
        DropInfo(1051576, 1), // Romantic Warrior [F]
        DropInfo(1070106, 1), // Warrior's Steps [M]
        DropInfo(1071122, 1), // Warrior's Steps [F]
        DropInfo(1103149, 1), // Defender's Stone
        DropInfo(1702877, 1), // Mu Young's Sword

        // Red Lotus Spirit Walker Set
        DropInfo(1005363, 1), // Red Lotus Spirit Walker's Flower
        DropInfo(1053441, 1), // Red Lotus Spirit Walker's Attire
        DropInfo(1073357, 1), // Red Lotus Spirit Walker's Geta
        DropInfo(1103195, 1), // Red Lotus Spirit Walker's Dark Tent
        DropInfo(1702927, 1), // Red Lotus Spirit Walker's Fan

        // Sky Flower Butterfly Set
        DropInfo(1005399, 1), // Flowery Butterfly
        DropInfo(1050530, 1), // Sky Whisper
        DropInfo(1051601, 1), // Gentle Bud
        DropInfo(1073378, 1), // Butterfly Shoes
        DropInfo(1103212, 1), // Flowery Cloud Melody
        DropInfo(1702945, 1), // Sky Flower Butterfly

        // Red Warrior Set
        DropInfo(1005457, 1), // Red Warrior Hat
        DropInfo(1053515, 1), // Red Warrior Outfit
        DropInfo(1103231, 1), // Red Warrior Cape
        DropInfo(1115091, 1), // Red Warrior Chat Ring
        DropInfo(1115180, 1), // Red Warrior Label Ring
        DropInfo(1702969, 1), // Red Warrior Katana

        // Emerald Poem Set
        DropInfo(1005540, 1), // Emerald Drop
        DropInfo(1050550, 1), // Royal Palace Artist
        DropInfo(1051620, 1), // Royal Court Artist
        DropInfo(1073444, 1), // Emerald Shoes
        DropInfo(1103256, 1), // Glorious Shroud
        DropInfo(1703002, 1), // Emerald Poem

        // Ebony Set
        DropInfo(1000116, 1), // Ebony Cloud
        DropInfo(1001138, 1), // Ebony Scent
        DropInfo(1050577, 1), // Ebony Biho
        DropInfo(1051649, 1), // Ebony Suho
        DropInfo(1070118, 1), // Ebony Leather Shoes
        DropInfo(1071134, 1), // Ebony Silk Shoes
        DropInfo(1703068, 1), // Ebony Fan

        // Yin and Yang Energy Set
        DropInfo(1005909, 1), // Tiger Flower Hairpin
        DropInfo(1053794, 1), // Heroic Hogul Suit
        DropInfo(1053795, 1), // Heroic Hogul Dress
        DropInfo(1073597, 1), // Brave Warrior's Steps
        DropInfo(1073598, 1), // Loyal Warrior's Steps
        DropInfo(1103393, 1), // Faithful Tiger's Blessing
        DropInfo(1703147, 1), // Brave Tiger's Spirit

        // Hard-earned Power Set
        DropInfo(1005707, 1), // Hat of Hard-earned Power (M)
        DropInfo(1005708, 1), // Hat of Hard-earned Power (F)
        DropInfo(1053670, 1), // Outfit of Hard-earned Power (M)
        DropInfo(1053671, 1), // Outfit of Hard-earned Power (F)
        DropInfo(1073511, 1), // Shoes of Hard-earned Power (M)
        DropInfo(1073512, 1), // Shoes of Hard-earned Power (F)
        DropInfo(1103316, 1), // Cape of Hard-earned Power
        DropInfo(1703064, 1), // Weapon of Hard-earned Power

        DropInfo(1115059, 1), // Plum Blossom Chat Ring
        DropInfo(1115148, 1), // Plum Blossom Label Ring
        DropInfo(1702862, 1), // Night Procession Spirit Lamp Weapon
        DropInfo(1702990, 1), // Descendant of Dragons
    )

    // Pyonta - Overseas
    @JvmField
    val SSB_INFOS_17: Set<DropInfo> = Util.makeSet(
        // Princess of Time Set
        DropInfo(1003975, 1), // Princess of Time Veil
        DropInfo(1052668, 1), // Princess of Time Dress
        DropInfo(1072869, 1), // Princess of Time Heels
        DropInfo(1082554, 1), // Princess of Time Gloves
        DropInfo(1102622, 1), // Princess of Time Pocket Watch

        // Superstar Pink Bean Set
        DropInfo(1005375, 1), // Superstar Pink Bean Horned Headphones
        DropInfo(1053446, 1), // Superstar Pink Bean Onesie

        // Fluffy Bunny Set
        DropInfo(1005455, 1), // Fluffy Bunny Hoodie
        DropInfo(1053513, 1), // Fluffy Bunny Outfit

        // Night Magician Set
        DropInfo(1000105, 1), // Night Hat
        DropInfo(1001128, 1), // Magician Hat
        DropInfo(1050532, 1), // Night Magician [M]
        DropInfo(1051603, 1), // Night Magician [F]
        DropInfo(1115088, 1), // Night Magician Chat Ring
        DropInfo(1115177, 1), // Night Magician Label Ring
        DropInfo(1702953, 1), // Magic Crest
        DropInfo(5010179, 1), // The Magic of Space

        // Fluffy Cloud Set
        DropInfo(1005525, 1), // Fluffy Star Cloud Hairpin
        DropInfo(1005526, 1), // Fluffy Heart Cloud Hairpin
        DropInfo(1012715, 1), // Bursting Rainbow
        DropInfo(1053570, 1), // Puffy Cloud Overalls
        DropInfo(1053571, 1), // Puffy Cloud Dress
        DropInfo(1073435, 1), // Sparkly Rainbow Shoes
        DropInfo(1702992, 1), // Fluffy Cloud Balloon

        // Blue Robin Set
        DropInfo(1005539, 1), // Blue Robin Hat
        DropInfo(1050548, 1), // Blue Robin Outfit [M]
        DropInfo(1051618, 1), // Blue Robin Outfit [F]
        DropInfo(1073443, 1), // Blue Robin Shoes
        DropInfo(1082748, 1), // Blue Robin Gloves
        DropInfo(1103255, 1), // Blue Robin Cape
        DropInfo(1702999, 1), // Blue Robin's Letter

        // Bling Coral Set
        DropInfo(1005550, 1), // Bling Coral Hair Pin
        DropInfo(1053584, 1), // Bling Coral Tailcoat
        DropInfo(1053585, 1), // Bling Coral Dress
        DropInfo(1103259, 1), // Bling Coral Cape
        DropInfo(1703007, 1), // Bling Coral Staff

        // Shadow Argyle Set
        DropInfo(1005664, 1), // Shadow Bunny Headband
        DropInfo(1005665, 1), // Shadow Bear Headband
        DropInfo(1053646, 1), // Red Shadow Argyle Knit
        DropInfo(1053647, 1), // Black Shadow Argyle Knit

        // Hand-Knit Bunny Doll Set
        DropInfo(1005668, 1), // Black Hand-Knit Bunny Doll Hat
        DropInfo(1005669, 1), // White Hand-Knit Bunny Doll Hat
        DropInfo(1053650, 1), // Black Hand-Knit Bunny Doll T-Shirt
        DropInfo(1053651, 1), // White Hand-Knit Bunny Doll T-Shirt
        DropInfo(1073496, 1), // Hand-Knit Bunny Doll Shoes
        DropInfo(1103309, 1), // Black Hand-Knit Bunny Doll Cape
        DropInfo(1103310, 1), // White Hand-Knit Bunny Doll Cape
        DropInfo(1703056, 1), // Hand-Knit Bunny Doll Weapon

        // Sweetest Dream Set
        DropInfo(1005793, 1), // Sweetest Dream Hat
        DropInfo(1005794, 1), // Sweetest Dream Ribbon Hairband
        DropInfo(1012740, 1), // Sweetest Dream Face Accessory
        DropInfo(1053714, 1), // Sweetest Dream Overcoat
        DropInfo(1053715, 1), // Sweetest Dream Hoodie
        DropInfo(1073539, 1), // Sweetest Dream Anklet (Blue)
        DropInfo(1073540, 1), // Sweetest Dream Anklet (Pink)
        DropInfo(1103338, 1), // Sweetest Dream Cape
        DropInfo(1703090, 1), // Sweetest Dream Weapon

        // Ocean Heir Set
        DropInfo(1005799, 1), // Blue Ocean Prince Hat
        DropInfo(1005800, 1), // Violet Ocean Princess Hat
        DropInfo(1053722, 1), // Blue Ocean Prince Outfit
        DropInfo(1053723, 1), // Violet Ocean Princess Outfit
        DropInfo(1703093, 1), // Ocean Heir Weapon

        // Ocean Heir Set
        DropInfo(1005865, 1), // Spirit Collector Crown
        DropInfo(1012753, 1), // Spirit Jewel
        DropInfo(1022311, 1), // Spirit Overflow
        DropInfo(1032327, 1), // Spirit Bond
        DropInfo(1050598, 1), // Spirit Collector Robe [M]
        DropInfo(1051672, 1), // Spirit Collector Robe [F]
        DropInfo(1073577, 1), // Spirit Steps
        DropInfo(1103374, 1), // Spirit Collector Umbrella
        DropInfo(1115230, 1), // Spirit Chat Ring
        DropInfo(1115332, 1), // Spirit Label Ring
        DropInfo(1703126, 1), // Spirit Collector Lantern

        DropInfo(1005401, 1), // Poker Face Bunny Ears
        DropInfo(1005440, 1), // Cherry Blossom Bunny Hairpin (Day)
        DropInfo(1005441, 1), // Cherry Blossom Fox Hairpin (Night)
        DropInfo(1005674, 1), // Orchid Hairpin
        DropInfo(1005675, 1), // Lucid Hairpin
        DropInfo(1005676, 1), // Will Hairpin
        DropInfo(1005677, 1), // Damien Hairpin
        DropInfo(1012697, 1), // Poker Face Accessory
        DropInfo(1073379, 1), // Ghost Transformation Shoes
        DropInfo(1702902, 1), // Celestial Staff
    )

    // Pyonta - Starry Sky
    @JvmField
    val SSB_INFOS_18: Set<DropInfo> = Util.makeSet(
        // Rose Constellation Set
        DropInfo(1004894, 1), // Star's Melody
        DropInfo(1004895, 1), // Star's Song
        DropInfo(1050444, 1), // Star's Serenade [M]
        DropInfo(1051512, 1), // Star's Serenade [F]
        DropInfo(1070085, 1), // Constellation Shoes
        DropInfo(1071102, 1), // Constellation Heels
        DropInfo(1102992, 1), // Star Shadow
        DropInfo(1702735, 1), // Rose Constellation

        // Starlit Set
        DropInfo(1004949, 1), // Starlit Dreams Cowl
        DropInfo(1053159, 1), // Starlit Dreams Robe
        DropInfo(1073213, 1), // Starlit Dreamwalkers
        DropInfo(1702756, 1), // Starlit Dreamweaver

        // Golden Eventides Set
        DropInfo(1005032, 1), // Golden Memory
        DropInfo(1005033, 1), // Ornate Golden-trimmed Memory
        DropInfo(1050470, 1), // Midnight Moonlight Outfit
        DropInfo(1051537, 1), // Midnight Moonlight Outfit
        DropInfo(1073246, 1), // Gold Strap Shoes
        DropInfo(1103050, 1), // Golden Flash
        DropInfo(1702790, 1), // Golden Eventides

        // Master Stella Set
        DropInfo(1000097, 1), // Night Ciel
        DropInfo(1001120, 1), // Night Elodie
        DropInfo(1005209, 1), // Misty Moonlight
        DropInfo(1005210, 1), // Misty Starlight
        DropInfo(1012659, 1), // Pure Nostalgia
        DropInfo(1050497, 1), // Majestic Moonlight Attire
        DropInfo(1051565, 1), // Shimmering Starlight Attire
        DropInfo(1070100, 1), // Majestic Moonlight Oxfords
        DropInfo(1071117, 1), // Shimmering Starlight Pumps
        DropInfo(1103126, 1), // Misty Nocturne
        DropInfo(1103127, 1), // Misty Fantasia
        DropInfo(1702856, 1), // Infinite Star Cluster

        // Starkeeper Set
        DropInfo(1005368, 1), // Twinkling Glass Star
        DropInfo(1005369, 1), // Twinkling Morning Star
        DropInfo(1050523, 1), // Starkeeper [M]
        DropInfo(1051593, 1), // Starkeeper [F]
        DropInfo(1070113, 1), // White Socks and Star Shoes
        DropInfo(1071129, 1), // Knee Highs and Star Shoes
        DropInfo(1082744, 1), // Knot of Memory
        DropInfo(1702928, 1), // Record of the Stars

        // Stargazer Set
        DropInfo(1005403, 1), // Stargazer Ballcap
        DropInfo(1005404, 1), // Stargazer Bonnet
        DropInfo(1012699, 1), // Stargazer Face Accessory
        DropInfo(1053474, 1), // Stargazer Outfit (M)
        DropInfo(1053475, 1), // Stargazer Outfit (F)
        DropInfo(1073381, 1), // Stargazer Shoes
        DropInfo(1103215, 1), // Stargazer Cape
        DropInfo(1702948, 1), // Stargazer Planet

        // Midnight Moonlight Set
        DropInfo(1005419, 1), // Shining Moonlight
        DropInfo(1005420, 1), // Gloomy Moonlight
        DropInfo(1050534, 1), // Le Luna
        DropInfo(1051605, 1), // La Luna
        DropInfo(1073390, 1), // Shining Moonwalkers
        DropInfo(1103221, 1), // Twinkling Starfield
        DropInfo(1702956, 1), // Moonlight Lamp

        // Milky Way Night Set
        DropInfo(1005579, 1), // Aurora Crown
        DropInfo(1050558, 1), // Pure Galaxy
        DropInfo(1051628, 1), // Silent Galaxy
        DropInfo(1073463, 1), // Enamel Galaxy
        DropInfo(1103280, 1), // Milky Way Night
        DropInfo(1703022, 1), // Aurora Waltz

        // Dark Night Flight Set
        DropInfo(1005666, 1), // Dark Night Flight Hat (M)
        DropInfo(1005667, 1), // Dark Night Flight Hat (F)
        DropInfo(1053648, 1), // Dark Night Flight Outfit (M)
        DropInfo(1053649, 1), // Dark Night Flight Outfit (F)
        DropInfo(1073495, 1), // Dark Night Flight Shoes
        DropInfo(1103308, 1), // Dark Night Flight Cape
        DropInfo(1703055, 1), // Dark Night Flight Weapon

        // Blue Evening Starlight Set
        DropInfo(1005820, 1), // Blue Evening Beret
        DropInfo(1050589, 1), // Starlight Researcher [M]
        DropInfo(1051662, 1), // Starlight Researcher [F]
        DropInfo(1073552, 1), // Blue Evening Stroll
        DropInfo(1103351, 1), // Blue Constellation
        DropInfo(1703106, 1), // Blue Evening Starlight

        // Lonely Dream Set
        DropInfo(1005879, 1), // Daydream Ribbon
        DropInfo(1053778, 1), // Midnight Dream
        DropInfo(1053779, 1), // Midday Dream
        DropInfo(1073586, 1), // Daydream Shoes
        DropInfo(1703134, 1), // Lonely Baby Bear


        DropInfo(1022287, 1), // Star Contractor
        DropInfo(1103218, 1), // Moon-and-Star Backpack
        DropInfo(1702984, 1), // Sea of Stars Paper Boat Weapon
        DropInfo(1703102, 1), // Whale Constellation Sword
    )

    // Pyonta - Summer and Winter
    @JvmField
    val SSB_INFOS_19: Set<DropInfo> = Util.makeSet(
        // Snow Flower Set
        DropInfo(1004453, 1), // Snow Bunny Beret
        DropInfo(1050359, 1), // Cool Snow Flower
        DropInfo(1051429, 1), // Sweet Snow Flower
        DropInfo(1070067, 1), // Cozy Snow Flower [M]
        DropInfo(1071083, 1), // Cozy Snow Flower [F]
        DropInfo(1102811, 1), // Snow Bloom
        DropInfo(1702570, 1), // Fluffy Snow Bunny

        // Blue Marine Set
        DropInfo(1004643, 1), // Blue Marine Cap
        DropInfo(1050395, 1), // Blue Marine Uniform (M)
        DropInfo(1051466, 1), // Blue Marine Uniform (F)
        DropInfo(1102877, 1), // Blue Marine Sunshine
        DropInfo(1702638, 1), // Blue Marine Thirst For Knowledge

        // Cozy Fur Set
        DropInfo(1004708, 1), // Cozy Fur Hat
        DropInfo(1050418, 1), // Cozy Fur Outfit [M]
        DropInfo(1051487, 1), // Cozy Fur Outfit [F]
        DropInfo(1073129, 1), // Cozy Fur Shoes
        DropInfo(1702660, 1), // Snowman Weapon

        // Master Snow Set
        DropInfo(1004897, 1), // Snow King
        DropInfo(1004898, 1), // Snow Queen
        DropInfo(1012611, 1), // Snowy Eyeliner (F)
        DropInfo(1012612, 1), // Snowy Eyeliner (M)
        DropInfo(1050445, 1), // King's Banquet
        DropInfo(1051513, 1), // Queen's Evening Party
        DropInfo(1070086, 1), // Fancy Dance Shoes
        DropInfo(1071103, 1), // Brilliant Dance Shoes
        DropInfo(1102988, 1), // Winter's Whisper
        DropInfo(1702736, 1), // Frost Staff

        // Cozy Winter Set
        DropInfo(1005083, 1), // Mist Puppy
        DropInfo(1005084, 1), // Flushed Puppy
        DropInfo(1050477, 1), // Soft Mist
        DropInfo(1051544, 1), // Soft Blushed
        DropInfo(1073255, 1), // Soft Boots
        DropInfo(1103072, 1), // Soft Cloud
        DropInfo(1702807, 1), // Steamed Sweet

        // Starry Summer Night Set
        DropInfo(1005221, 1), // Starry Summer Night Hat
        DropInfo(1053344, 1), // Starry Summer Night Outfit (F)
        DropInfo(1053345, 1), // Starry Summer Night Outfit (M)
        DropInfo(1073303, 1), // Starry Summer Night Shoes
        DropInfo(1702860, 1), // Starry Summer Night Weapon

        // Glimmering Snowflake Set
        DropInfo(1005272, 1), // Snowflake Earmuffs
        DropInfo(1050507, 1), // Snowflake Pea Coat [M]
        DropInfo(1051577, 1), // Snowflake Pea Coat [F]
        DropInfo(1073322, 1), // Snowflake Snowboots
        DropInfo(1103152, 1), // Glimmering Snowflakes
        DropInfo(1702882, 1), // Snowflake Sugarpop

        // Petite Penguin Set
        DropInfo(1005444, 1), // Petite Penguin Hat [M]
        DropInfo(1005445, 1), // Petite Penguin Hat [F]
        DropInfo(1053508, 1), // Petite Penguin Outfit [M]
        DropInfo(1053509, 1), // Petite Penguin Outfit [F]
        DropInfo(1073397, 1), // Petite Penguin Shoes [M]
        DropInfo(1073398, 1), // Petite Penguin Shoes [F]
        DropInfo(1103227, 1), // Petite Penguin Cape [M]
        DropInfo(1103228, 1), // Petite Penguin Cape [F]
        DropInfo(1702966, 1), // Petite Penguin

        // Maple Vacation Set
        DropInfo(1000111, 1), // Maple Vacation Hat [M]
        DropInfo(1001133, 1), // Maple Vacation Hat [F]
        DropInfo(1050553, 1), // Maple Vacation Outfit [M]
        DropInfo(1051623, 1), // Maple Vacation Outfit [F]
        DropInfo(1073446, 1), // Maple Vacation Sandals

        // Dreaming Traveler Set
        DropInfo(1005554, 1), // Twinkling Heart
        DropInfo(1050554, 1), // Dreamy Wanderer
        DropInfo(1051624, 1), // Dreamy Traveler
        DropInfo(1073450, 1), // Lightstep Sandals
        DropInfo(1103262, 1), // Pouring Sunlight
        DropInfo(1703008, 1), // Dreaming Traveler

        // Warm Yearning/Longing Set
        DropInfo(1005659, 1), // Lovely Muffs
        DropInfo(1050570, 1), // Warm Yearning
        DropInfo(1051642, 1), // Warm Longing
        DropInfo(1073491, 1), // Lovely Shoes
        DropInfo(1103306, 1), // Lovely Dazzlers
        DropInfo(1703052, 1), // Heartfelt Sentiments

        // Ocean's Calling Set
        DropInfo(1005819, 1), // Shiny Coral Hairpin
        DropInfo(1053734, 1), // Ocean's Calling Suit
        DropInfo(1053735, 1), // Ocean's Calling Dress
        DropInfo(1073549, 1), // Ocean's Echo Shoes
        DropInfo(1073550, 1), // Deep Sea's Echo Shoes
        DropInfo(1103350, 1), // Mysterious Underwater Cape
        DropInfo(1703104, 1), // Deep Sea Turban Shell Cane

        DropInfo(1005268, 1), // Fluffy Gray Hat
        DropInfo(1005500, 1), // Red Fluffball Hat
        DropInfo(1012709, 1), // Chilled Blush
        DropInfo(1050338, 1), // Maple Leaf High Swimsuit (M)
        DropInfo(1050544, 1), // Fluffy Poncho
        DropInfo(1051407, 1), // Maple Leaf High Swimsuit (F)
        DropInfo(1051615, 1), // Soft Poncho
        DropInfo(1702833, 1), // Oceanic Requiem Weapon
    )

    init {
        initializeSSBInfos()
    }

    @Volatile
    private var allSsbInfos: Set<DropInfo>? = null

    /** Every pool's items in one set, for ssb.rotationDays=0. */
    private fun allSsbInfos(): Set<DropInfo> {
        allSsbInfos?.let { return it }
        val merged: MutableSet<DropInfo> = LinkedHashSet()
        SSBs.forEach { merged.addAll(it) }
        val all = Collections.unmodifiableSet(merged)
        allSsbInfos = all
        return all
    }

    private fun initializeSSBInfos() {
        SSBs.add(SSB_INFOS_1)
        SSBs.add(SSB_INFOS_2)
        SSBs.add(SSB_INFOS_3)
        SSBs.add(SSB_INFOS_4)
        SSBs.add(SSB_INFOS_5)
        SSBs.add(SSB_INFOS_6)
        SSBs.add(SSB_INFOS_7)
        SSBs.add(SSB_INFOS_8)
        SSBs.add(SSB_INFOS_9)
        SSBs.add(SSB_INFOS_10)
        SSBs.add(SSB_INFOS_11)
        SSBs.add(SSB_INFOS_12)
        SSBs.add(SSB_INFOS_13)
        SSBs.add(SSB_INFOS_14)
        SSBs.add(SSB_INFOS_15)
        SSBs.add(SSB_INFOS_16)
        SSBs.add(SSB_INFOS_17)
        SSBs.add(SSB_INFOS_18)
        SSBs.add(SSB_INFOS_19)
    }
}
