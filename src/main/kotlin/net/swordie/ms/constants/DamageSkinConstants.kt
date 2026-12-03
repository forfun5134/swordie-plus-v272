package net.swordie.ms.constants

import net.swordie.ms.loaders.DataTable
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.util.Util
import java.util.function.Supplier
import java.util.stream.Collectors

/**
 * The damage skins the server knows by item id, and the storage rules (the slots an account starts with and the
 * most a slot expansion coupon raises them to).
 *
 * The big table is the auto-generated skin list of the v232 data; the tables in resources/data say which items a
 * skin is traded as and how long it lasts.
 */
object DamageSkinConstants {

    /** Damage Skin Storage slots an account starts with. */
    const val START_SLOTS = 35

    /** The most a Damage Skin Slot Expansion Coupon raises them to (its String.wz text: up to 96). */
    const val MAX_SLOTS = 96

    /** The client's own text for it (StringPool 0x35bb): current and max slots. */
    const val SLOTS_AT_MAX =
        "Damage Skin Storage Slots\nhave a maximum of %d / %d slots\nand cannot be expanded."

    private val damageSkin: Map<Int, Int> = mapOf(
        // region Auto-generated Damage Skin Map
        2431965 to 0, // Basic Damage Skin
        2433271 to 0, // Basic Damage Skin
        2438159 to 0, // Basic Damage Skin
        2431966 to 1, // Digitized Damage Skin
        2432084 to 1, // Digitized Damage Skin
        2433260 to 1, // Digitized Damage Skin
        2434239 to 1, // Digitized Damage Skin
        2435172 to 1, // Digitized Damage Skin
        2438160 to 1, // Digitized Damage Skin
        2431967 to 2, // Kritias Damaged Skin
        2438161 to 2, // Kritias Damage Skin
        2432131 to 3, // Party Quest Damage Skin
        2437009 to 3, // Party Quest Damage Skin
        2438162 to 3, // Party Quest Damage Skin
        2432153 to 4, // Hard-Hitting Damage Skin
        2432638 to 4, // Hard-hitting Damage Skin
        2432659 to 4, // Hard-hitting Damage Skin
        2433261 to 4, // Hard-Hitting Damage Skin
        2436688 to 4, // Hard-hitting Damage Skin
        2438163 to 4, // Hard-hitting Damage Skin
        2432154 to 5, // Sweet Tea Cake Damage Skin
        2432637 to 5, // Sweet Tea Cake Damage Skin
        2432658 to 5, // Sweet Tea Cake Damage Skin
        2433264 to 5, // Sweet Tea Cake Damage Skin
        2435045 to 5, // Sweet Tea Cake Damage Skin
        2436100 to 5, // Sweet Tea Cake Damage Skin
        2438164 to 5, // Sweet Tea Cake Damage Skin
        2432207 to 6, // Club Henesys
        2438165 to 6, // Club Henesys Damage Skin
        2432354 to 7, // Merry Christmas Damage Skin
        2434975 to 7, // Merry Christmas Damage Skin
        2432355 to 8, // Snowflake Damage Skin
        2432972 to 8, // Snowflake Damage Skin
        2434976 to 8, // Snowflake Damage Skin
        2435173 to 8, // Snowflake Damage Skin
        2438167 to 8, // Snowflake Damage Skin
        2432465 to 9, // Alicia's Damage Skin
        2438168 to 9, // Alicia's Damage Skin
        2432479 to 10, // Dorothy's Damage Skin
        2438169 to 10, // Dorothy's Damage Skin
        2432526 to 11, // Keyboard Warrior Damage Skin
        2432639 to 11, // Keyboard Warrior Damage Skin
        2432660 to 11, // Keyboard Warrior Damage Skin
        2433262 to 11, // Keyboard Warrior Damage Skin
        2435174 to 11, // Keyboard Warrior Damage Skin
        2436038 to 11, // Keyboard Warrior Damage Skin
        2438170 to 11, // Keyboard Warrior Damage Skin
        2432532 to 12, // Gentle Springtime Breeze Damage Skin
        2433107 to 12, // Damage Skin - Springtime Breeze
        2435102 to 12, // Gentle Springtime Breeze Damage Skin
        2435478 to 12, // Gentle Springtime Breeze Damage Skin
        2438171 to 12, // Gentle Springtime Breeze Damage Skin
        2432592 to 13, // Singles Army Damage Skin
        2433160 to 13, // Lonely Single Damage Skin
        2433263 to 13, // Singles Army Damage Skin
        2438172 to 13, // Singles Army Damage Skin
        2432640 to 14, // Reminiscence Damage Skin
        2432661 to 14, // Reminiscence Damage Skin
        2433265 to 14, // Reminiscence Damage Skin
        2435175 to 14, // Reminiscence Damage Skin
        2438173 to 14, // Reminiscence Damage Skin
        2438461 to 14, // Reminiscence Damage Skin
        2432710 to 15, // Orange Mushroom Damage Skin
        2433266 to 15, // Orange Mushroom Damage Skin
        2433919 to 15, // Orange Mushroom Damage Skin
        2435170 to 15, // Orange Mushroom Damage Skin
        2436035 to 15, // Orange Mushroom Damage Skin
        2438174 to 15, // Orange Mushroom Damage Skin
        2432836 to 16, // Crown Damage Skin
        2434980 to 16, // Crown Damage Skin
        2435176 to 16, // Crown Damage Skin
        2438175 to 16, // Crown Damage Skin
        2432973 to 17, // Monotone Damage Skin
        2433158 to 17, // Monotone Damage Skin
        2433897 to 17, // Monotone Damage Skin
        2435177 to 17, // Monotone Damage Skin
        2435834 to 17, // Monotone Damage Skin
        2438176 to 17, // Monotone Damage Skin
        2433063 to 18, // Star Planet Damage Skin
        2435510 to 18, // Star Planet Damage Skin
        2438177 to 18, // Star Planet Damage Skin
        2439572 to 18, // Star Planet Damage Skin
        2433456 to 19, // Hangul Day Damage Skin
        2438179 to 19, // Hangul Day Damage Skin
        2433178 to 20, // Halloween Damage Skin
        2435169 to 20, // Halloween Damage Skin
        2435726 to 20, // Halloween Damage Skin
        2438178 to 20, // Halloween Damage Skin
        2631138 to 20, // Halloween Damage Skin
        2433631 to 22, // [Nene Chicken Damage Skin]
        2433655 to 22, // [Nene Chicken Damage Skin]
        2433456 to 21, // Hangul Day Damage Skin
        2438179 to 21, // Hangul Day Damage Skin
        2438180 to 22, // Nene Chicken Damage Skin
        2433715 to 23, // Striped Damage Skin
        2434979 to 23, // Striped Damage Skin
        2435024 to 23, // Striped Damage Skin
        2435571 to 23, // Striped Damage Skin
        2436101 to 23, // Striped Damage Skin
        2438181 to 23, // Striped Damage Skin
        2433804 to 24, // Couples Army Damage Skin
        2435101 to 24, // Couples Army Damage Skin
        2435168 to 24, // Couples Army Damage Skin
        2438182 to 24, // Couples Army Damage Skin
        2438183 to 25, // Full of Stars Damage Skin
        2433913 to 26, // Yeti and Pepe Damage Skin
        2435025 to 26, // Yeti and Pepe Damage Skin
        2436036 to 26, // Yeti and Pepe Damage Skin
        2438184 to 26, // Yeti and Pepe Damage Skin
        2433980 to 27, // Slime and Mushroom Damage Skin
        2434741 to 27, // Slime and Mushroom Damage Skin
        2435026 to 27, // Slime and Mushroom Damage Skin
        2437527 to 27, // Slime and Mushroom Damage Skin
        2438185 to 27, // Slime and Mushroom Damage Skin
        2433981 to 28, // Pink Bean Damage Skin
        2434742 to 28, // Pink Bean Damage Skin
        2438186 to 28, // Pink Bean Damage Skin
        2438421 to 28, // Pink Bean Damage Skin
        2433990 to 29, // Pig Bar Damage Skin
        2434248 to 34, // Rainbow Boom Damage Skin
        2435027 to 34, // Rainbow Boom Damage Skin
        2435117 to 34, // Rainbow Boom Damage Skin
        2435477 to 34, // Rainbow Boom Damage Skin
        2438188 to 34, // Rainbow Boom Damage Skin
        2433362 to 35, // Night Sky Damage Skin
        2433666 to 36, // Mashmellow Damage Skin
        2434274 to 36, // Marshmallow Damage Skin
        2435029 to 36, // Marshmallow Damage Skin
        2435490 to 36, // Marshmallow Damage Skin
        2438190 to 36, // Marshmallow Damage Skin
        2434289 to 37, // Mu Lung Dojo Damage Skin
        2438191 to 37, // Mu Lung Dojo Damage Skin
        2434390 to 38, // Teddy Damage Skin
        2436099 to 38, // Teddy Damage Skin
        2437712 to 38, // Teddy Damage Skin
        2438192 to 38, // Teddy Ursus Damage Skin
        2434391 to 39, // Mighty Ursus Damage Skin
        2436034 to 39, // Mighty Ursus Damage Skin
        2438193 to 39, // Mighty Ursus Damage Skin
        2438194 to 40, // Scorching Heat Damage Skin
        2434528 to 41, // USA Damage Skin
        2438195 to 41, // USA Damage Skin
        2434529 to 42, // Churro Damage Skin
        2438196 to 42, // Churro Damage Skin
        2434530 to 43, // Singapore Night Damage Skin
        2438197 to 43, // Singapore Night Damage Skin
        2433571 to 44, // Scribble Crush Damage Skin
        2434546 to 44, // Scribbler Damage Skin
        2436531 to 44, // Scribbler Damage Skin
        2438198 to 44, // Scribbler Damage Skin
        2434374 to 45, // Autumn Festival Full Moon Damage Skin
        2434574 to 45, // Full Moon Damage Skin
        2438199 to 45, // Full Moon Damage Skin
        2434575 to 46, // Sunny Damage Skin
        2435171 to 46, // Sunny Damage Skin
        2435727 to 46, // Sunny Damage Skin
        2438200 to 46, // Sunny Damage Skin
        2432804 to 47, // Princess No Damage Skin (Permanent)
        2434654 to 48, // Murgoth Damage Skin
        2435325 to 48, // Murgoth Damage Skin
        2437727 to 48, // Murgoth Damage Skin
        2438202 to 48, // Murgoth Damage Skin
        2435326 to 49, // Nine-Tailed Fox Damage Skin
        2432749 to 50, // Zombie Damage Skin
        2434710 to 51, // MVP Special Damage Skin
        2438205 to 51, // MVP Special Damage Skin
        2434824 to 53, // Monster Park Damage Skin
        2438207 to 53, // Monster Park Damage Skin
        2438157 to 57, // Christmas Jubilation Damage Skin
        2438166 to 57, // Christmas Jubilation Damage Skin
        2438211 to 77, // Heroes Phantom Damage Skin
        2435043 to 77, // Heroes Phantom Damage Skin
        2435044 to 78, // Heroes Mercedes Damage Skin
        2435665 to 77, // Heroes Phantom Damage Skin
        2435666 to 78, // Heroes Mercedes Damage Skin
        2436041 to 77, // Heroes Phantom Damage Skin
        2436042 to 78, // Heroes Mercedes Damage Skin
        2438212 to 78, // Heroes Mercedes Damage Skin
        2434499 to 79, // Autumn Festival Fireworks Damage Skin
        2435046 to 79, // Fireworks Damage Skin
        2436097 to 79, // Fireworks Damage Skin
        2437710 to 79, // Fireworks Damage Skin
        2435047 to 80, // Heart Balloon Damage Skin
        2435140 to 81, // Neon Sign Damage Skin
        2435836 to 81, // Neon Sign Damage Skin
        2438215 to 81, // Neon Sign Damage Skin
        2435141 to 82, // Freeze Tag Damage Skin
        2437244 to 82, // Freeze Tag Damage Skin
        2438216 to 82, // Freeze Tag Damage Skin
        2435179 to 83, // Candy Damage Skin
        2436096 to 83, // Candy Damage Skin
        2438217 to 83, // Candy Damage Skin
        2435162 to 84, // Antique Gold Damage Skin
        2435157 to 85, // Calligraphy Damage Skin
        2436098 to 85, // Calligraphy Damage Skin
        2438219 to 85, // Calligraphy Damage Skin
        2435158 to 86, // Explosion Damage Skin
        2435835 to 86, // Explosion Damage Skin
        2438220 to 86, // Explosion Damage Skin
        2435159 to 87, // Snow-wing Damage Skin
        2436687 to 87, // Snow-wing Damage Skin
        2438221 to 87, // Snow-wing Damage Skin
        2435160 to 88, // Miho Damage Skin
        2436044 to 88, // Miho Damage Skin
        2438222 to 88, // Miho Damage Skin
        2434663 to 89, // Donut Damage Skin
        2435182 to 90, // Musical Score Damage Skin
        2435725 to 90, // Musical Score Damage Skin
        2438224 to 90, // Musical Score Damage Skin
        2435166 to 91, // Moon Bunny Damage Skin
        2435850 to 91, // Moon Bunny Damage Skin
        2435184 to 92, // Forest of Tenacity Damage Skin
        2438226 to 92, // Forest of Tenacity Damage Skin
        2435222 to 93, // Festival Tortoise Damage Skin
        2436530 to 93, // Festival Tortoise Damage Skin
        2438227 to 93, // Festival Tortoise Damage Skin
        2435293 to 94, // April Fools' Damage Skin
        2438228 to 94, // April Fools' Damage Skin
        2435313 to 95, // Blackheart Day Damage Skin
        2438229 to 95, // Blackheart Day Damage Skin
        2435331 to 96, // Bubble April Fools' Damage Skin
        2435473 to 96, // Bubble April Fools' Damage Skin
        2438233 to 96, // Sparkling April Fools' Damage Skin
        2435332 to 97, // Retro April Fools' Damage Skin
        2438231 to 97, // Retro April Fools' Damage Skin
        2435333 to 98, // Monochrome April Fools' Damage Skin
        2435849 to 98, // Monochrome April Fools' Damage Skin
        2438232 to 98, // Monochrome April Fools' Damage Skin
        2435334 to 99, // Sparkling April Fools' Damage Skin
        2435474 to 99, // Sparkling April Fools' Damage Skin
        2435316 to 100, // Haste Damage Skin
        2438234 to 100, // Haste Damage Skin
        2435408 to 101, // 12th Anniversary Maple Leaf Damage Skin
        2438235 to 101, // 12th Anniversary Maple Leaf Damage Skin
        2438759 to 101, // 12th Anniversary Damage Skin
        2435427 to 102, // Cyber Damage Skin
        2438236 to 102, // Cyber Damage Skin
        2435428 to 103, // Cosmic Damage Skin
        2435839 to 103, // Cosmic Damage Skin
        2438237 to 103, // Cosmic Damage Skin
        2435429 to 104, // Choco Donut Damage Skin
        2438238 to 104, // Choco Donut Damage Skin
        2438240 to 104, // Monster Balloon Damage Skin
        2435456 to 105, // Lovely Damage Skin
        2435461 to 106, // Balloon Damage Skin
        2435493 to 106, // Monster Balloon Damage Skin
        2438241 to 107, // Bubble April Fools' Damage Skin
        2438242 to 108, // Sparkling April Fools' Damage Skin
        2435424 to 109, // Henesys Damage Skin
        2435959 to 109, // Wandering Soul Damage Skin (30 Day)
        2438243 to 109, // Henesys Damage Skin
        2435425 to 110, // Leafre Damage Skin
        2435958 to 110, // Masque's Puzzle Damage Skin (30 Day)
        2438244 to 110, // Leafre Damage Skin
        2435431 to 111, // Algebraic Damage Skin
        2438245 to 111, // Algebraic Damage Skin
        2435430 to 112, // Blue Flame Damage Skin
        2438246 to 112, // Blue Flame Damage Skin
        2438761 to 112, // Blue Flame Damage Skin
        2435432 to 113, // Purple Damage Skin
        2438247 to 113, // Purple Damage Skin
        2435433 to 114, // Nanopixel Damage Skin
        2438248 to 114, // Nanopixel Damage Skin
        2435521 to 116, // Crystal Damage Skin
        2435523 to 118, // Chocolate Damage Skin
        2435524 to 119, // Spark Damage Skin
        2436561 to 119, // Spark Damage Skin
        2435538 to 120, // Royal Damage Skin
        2438249 to 120, // Royal Damage Skin
        2435832 to 121, // Chrome Damage Skin (Ver. 1)
        2438250 to 121, // Chrome Damage Skin (Ver. 1)
        2435833 to 122, // Neon Lights Damage Skin
        2436360 to 122, // Neon Lights Damage Skin
        2438251 to 122, // Neon Lights Damage Skin
        2438252 to 123, // Spades Damage Skin
        2435840 to 124, // Gilded Damage Skin
        2438253 to 124, // Gilded Damage Skin
        2435841 to 125, // Batty Damage Skin
        2438254 to 125, // Batty Damage Skin
        2438255 to 126, // Monochrome April Fools' Damage Skin
        2435972 to 127, // Vanishing Journey Damage Skin
        2438256 to 127, // Vanishing Journey Damage Skin
        2436023 to 128, // Chu Chu Damage Skin
        2438257 to 128, // Chu Chu Damage Skin
        2436024 to 129, // Lachelein Damage Skin
        2438258 to 129, // Lachelein Damage Skin
        2436026 to 130, // Poison Flame Damage Skin
        2438259 to 130, // Poison Flame Damage Skin
        2436027 to 131, // Blue Shock Damage Skin
        2438260 to 131, // Blue Shock Damage Skin
        2436028 to 132, // Music Power Damage Skin
        2438261 to 132, // Music Power Damage Skin
        2436029 to 133, // Ransom Note Damage Skin
        2436045 to 134, // Starlight Aurora Damage Skin
        2438263 to 134, // Starlight Aurora Damage Skin
        2436085 to 135, // Chestnut Damage Skin
        2437709 to 135, // Chestnut Damage Skin
        2438264 to 135, // Chestnut Damage Skin
        2436083 to 136, // Twilight Damage Skin
        2437707 to 136, // Twilight Damage Skin
        2438265 to 136, // Twilight Damage Skin
        2436084 to 137, // Unyielding Fury Damage Skin
        2437708 to 137, // Unyielding Fury Damage Skin
        2438266 to 137, // Unyielding Fury Damage Skin
        2436103 to 138, // Gilded Moonlight Damage Skin
        2438158 to 138, // Gilded Moonlight Damage Skin
        2438267 to 138, // Gilded Moonlight Damage Skin
        2436131 to 139, // Hangul Day Traditional Damage Skin
        2438268 to 139, // Hangul Day Traditional Damage Skin
        2436140 to 140, // Gingko Leaf Damage Skin
        2438269 to 140, // Gingko Leaf Damage Skin
        2436206 to 141, // Detective Damage Skin
        2438270 to 141, // Detective Damage Skin
        2436182 to 142, // Silly Ghost Damage Skin
        2436212 to 143, // Hallowkitty Damage Skin
        2437851 to 143, // Hallowkitty Damage Skin
        2438272 to 144, // Pew Pew Damage Skin
        2436268 to 145, // Steamed Bun Damage Skin
        2436258 to 146, // Relic Damage Skin
        2438274 to 146, // Relic Damage Skin
        2436259 to 147, // Hieroglyph Damage Skin
        2438275 to 147, // Hieroglyph Damage Skin
        2436400 to 148, // Breakthrough Damage Skin
        2438276 to 148, // Breakthrough Damage Skin
        2436437 to 149, // Sheriff Damage Skin
        2438277 to 149, // Sheriff Damage Skin
        2436521 to 150, // Snowstorm Damage Skin
        2438278 to 150, // Snowstorm Damage Skin
        2436475 to 152, // Full of Hearts Damage Skin
        2436478 to 152, // Full of Hearts Damage Skin (30 Day)
        2436528 to 152, // Full of Hearts Damage Skin
        2438279 to 152, // Full of Hearts Damage Skin
        2436553 to 155, // Returned Legend Damage Skin
        2437697 to 155, // Returned Legend Damage Skin
        2438282 to 155, // Returned Legend Damage Skin
        2436560 to 156, // Mecha Damage Skin
        2438283 to 156, // Mecha Damage Skin
        2436578 to 157, // Foamy Friends Damage Skin
        2437767 to 157, // Foamy Friends Damage Skin
        2438284 to 157, // Foamy Friends Damage Skin
        2436611 to 158, // Magpie's Feather Damage Skin
        2438285 to 158, // Magpie's Feather Damage Skin
        2438286 to 159, // Persimmon Tree Damage Skin
        2436596 to 160, // Crystalline Damage Skin
        2436679 to 161, // Arcana Damage Skin
        2438287 to 161, // Arcana Damage Skin
        2436680 to 162, // Imperial Damage Skin
        2438288 to 162, // Imperial Damage Skin
        2436681 to 163, // Fafnir Damage Skin
        2438289 to 163, // Fafnir Damage Skin
        2436682 to 164, // AbsoLab Damage Skin
        2438290 to 164, // AbsoLab Damage Skin
        2436133 to 165, // Chick Damage Skin
        2436474 to 166, // XOXO Damage Skin
        2436785 to 167, // Honeybee Damage Skin
        2438293 to 167, // Honeybee Damage Skin
        2436810 to 168, // Evolution Damage Skin
        2438294 to 168, // Evolution Damage Skin
        2436951 to 169, // Constellation Damage Skin
        2437768 to 169, // Constellation Damage Skin
        2438295 to 169, // Constellation Damage Skin
        2436952 to 170, // Extraterrestrial Damage Skin
        2438296 to 170, // Extraterrestrial Damage Skin
        2436953 to 171, // Frozen Treat Damage Skin
        2438297 to 171, // Frozen Treat Damage Skin
        2437022 to 172, // Solar Eclipse Damage Skin
        2437769 to 172, // Solar Eclipse Damage Skin
        2438298 to 172, // Solar Eclipse Damage Skin
        2437023 to 173, // Prism Damage Skin
        2438299 to 173, // Prism Damage Skin
        2437024 to 174, // Starry Sky Damage Skin
        2438300 to 174, // Starry Sky Damage Skin
        2438301 to 175, // Party Quest Damage Skin
        2437164 to 176, // Cadena Damage Skin
        2438032 to 176, // Cadena Damage Skin
        2438302 to 176, // Cadena Damage Skin
        2438925 to 176, // Cadena Damage Skin
        2437238 to 177, // Black Rose Damage Skin
        2438303 to 177, // Black Rose Damage Skin
        2437495 to 180, // Stormcloud Damage Skin
        2438306 to 180, // Stormcloud Damage Skin
        2437496 to 181, // Drizzly Damage Skin
        2438307 to 181, // Drizzly Damage Skin
        2438308 to 182, // Luxe Damage Skin
        2437515 to 183, // Palm Frond Damage Skin
        2438309 to 183, // Palm Frond Damage Skin
        2437482 to 184, // Illium Damage Skin
        2438310 to 184, // Illium Damage Skin
        2438926 to 184, // Illium Damage Skin
        2437691 to 185, // Lightning Damage Skin
        2438311 to 185, // Lightning Damage Skin
        2438604 to 185, // Lightning Damage Skin
        2437716 to 186, // MapleStory Damage Skin (KR)
        2438312 to 186, // MapleStory Damage Skin
        2437735 to 187, // Rice Cake Damage Skin
        2438313 to 187, // Rice Cake Damage Skin
        2437736 to 188, // Popcorn Damage Skin
        2438314 to 188, // Popcorn Damage Skin
        2437854 to 189, // Pew Pew Damage Skin (Ver. 2)
        2438315 to 189, // Pew Pew Damage Skin (Ver. 2)
        2437877 to 190, // Master Crimson Damage Skin
        2438143 to 191, // Transcendent of Time Damage Skin
        2438144 to 192, // Superstar Damage Skin
        2438352 to 193, // Ark Damage Skin
        2438353 to 193, // Ark Damage Skin
        2438924 to 193, // Ark Damage Skin
        2438378 to 194, // Woof Woof Damage Skin
        2438379 to 195, // Heartthrob Damage Skin
        2438413 to 196, // Discovery Damage Skin
        2438414 to 196, // Discovery Damage Skin
        2438415 to 197, // Esfera Damage Skin
        2438416 to 197, // Esfera Damage Skin
        2438417 to 198, // Heavenly Damage Skin
        2438418 to 198, // Heavenly Damage Skin
        2438419 to 199, // Hybrid Damage Skin
        2438420 to 199, // Hybrid Damage Skin
        2438460 to 200, // Red Circuit Damage Skin
        2438485 to 200, // Red Circuit Damage Skin
        2438491 to 201, // Choco Bonbon Damage Skin
        2438492 to 201, // Choco Bonbon Damage Skin
        2438529 to 202, // Twelve Branches Damage Skin
        2438530 to 202, // Twelve Branches Damage Skin
        2438637 to 203, // Doodle Damage Skin
        2438672 to 204, // Funky Fools Damage Skin
        2438676 to 205, // Soccer Uniform Damage Skin
        2438713 to 205, // Soccer Uniform Damage Skin
        2438880 to 206, // Monster Damage Skin
        2438881 to 206, // Monster Damage Skin
        2438884 to 207, // 14th Street Damage Skin
        2438885 to 207, // 14th Street Damage Skin
        2439256 to 209, // Shinsoo Damage Skin
        2439298 to 209, // Shinsoo Damage Skin
        2439264 to 210, // Foggy Damage Skin
        2439265 to 210, // Foggy Damage Skin
        2439336 to 211, // Foggy Damage Skin
        2439337 to 211, // Foggy Damage Skin
        2439277 to 212, // Alliance Damage Skin
        2439338 to 212, // Alliance Damage Skin
        2439381 to 213, // Master Stellar Damage Skin
        2439392 to 214, // Labyrinth Flame Damage Skin
        2439393 to 214, // Labyrinth Flame Damage Skin
        2439394 to 215, // Labyrinth Flame Damage Skin
        2439395 to 215, // Labyrinth Flame Damage Skin
        2439407 to 216, // Living Chain Damage Skin
        2439408 to 216, // Living Chain Damage Skin
        2439616 to 218, // Challenge Damage Skin: Season 1
        2439617 to 218, // Challenge Damage Skin: Season 1
        2439652 to 219, // Harvest Damage Skin
        2439665 to 219, // Harvest Damage Skin
        2439683 to 221, // Hangul Day Damage Skin (KR)
        2439684 to 221, // Hangul Day Damage Skin (KR)
        2439685 to 222, // Hangul Day Traditional Damage Skin (KR)
        2439686 to 222, // Hangul Day Traditional Damage Skin (KR)
        2439768 to 223, // Hallowkitty Damage Skin V2
        2439769 to 223, // Hallowkitty Damage Skin V2
        2439925 to 224, // Detective Yettson and Peplock Damage Skin
        2439926 to 224, // Detective Yettson and Peplock Damage Skin
        2439927 to 225, // Pew Pew Damage Skin (Ver. 3)
        2439928 to 225, // Pew Pew Damage Skin (Ver. 3)
        2630132 to 227, // Adventure Damage Skin
        2630137 to 227, // Adventure Damage Skin
        2630010 to 228, // Dazzling Ruby Damage Skin
        2630178 to 229, // Returned Legend Damage Skin (Ver.2)
        2630179 to 229, // Returned Legend Damage Skin (Ver.2)
        2630213 to 230, // Origami Damage Skin
        2630214 to 230, // Origami Damage Skin
        2630380 to 231, // Adventure Damage Skin
        2630381 to 231, // Adventure Damage Skin
        2630235 to 232, // Brawlosseum Damage Skin
        2630236 to 232, // Brawlosseum Damage Skin
        2630224 to 233, // Pathfinder Damage Skin
        2630225 to 233, // Pathfinder Damage Skin
        2630262 to 234, // Serpent Damage Skin
        2630263 to 234, // Serpent Damage Skin
        2630264 to 235, // Shadow Damage Skin
        2630265 to 235, // Shadow Damage Skin
        2630266 to 236, // Little Oinkers Damage Skin
        2630267 to 236, // Little Oinkers Damage Skin
        2630384 to 237, // Sleek Slither Damage Skin
        2630385 to 237, // Sleek Slither Damage Skin
        2630400 to 238, // Drowsy Rabbit Damage Skin
        2630421 to 239, // Spring Day Pup Damage Skin
        2630434 to 239, // Spring Day Pup Damage Skin
        2630435 to 240, // Toben Hair Trend Damage Skin
        2630436 to 240, // Toben Hair Trend Damage Skin
        2630477 to 241, // Pixel Starry Damage Skin
        2630478 to 241, // Pixel Starry Damage Skin
        2630479 to 242, // Pixel Nine-Tailed Fox Damage Skin
        2630480 to 242, // Pixel Nine-Tailed Fox Damage Skin
        2630481 to 243, // Pixel Basic Damage Skin
        2630482 to 243, // Pixel Basic Damage Skin
        2630483 to 244, // Pixel Snowstorm Damage Skin
        2630484 to 244, // Pixel Snowstorm Damage Skin
        2630485 to 245, // Pixel Neon Lights Damage Skin
        2630486 to 245, // Pixel Neon Lights Damage Skin
        2630552 to 246, // Pixel Star Planet Damage Skin
        2630553 to 246, // Pixel Star Planet Damage Skin
        2630554 to 247, // Pixel Scorching Heat Damage Skin
        2630555 to 247, // Pixel Scorching Heat Damage Skin
        2630556 to 248, // Pixel Full of Hearts Damage Skin
        2630557 to 248, // Pixel Full of Hearts Damage Skin
        2630558 to 249, // Pixel Crow Damage Skin
        2630559 to 249, // Pixel Crow Damage Skin
        2630560 to 250, // Pixel 12th Anniversary Maple Leaf Damage Skin
        2630561 to 250, // Pixel 12th Anniversary Maple Leaf Damage Skin
        2630652 to 251, // Extreme Breakthrough Damage Skin
        2630653 to 251, // Extreme Breakthrough Damage Skin
        2630743 to 252, // Hoyoung Damage Skin
        2630744 to 252, // Hoyoung Damage Skin
        2630745 to 253, // Celestial Damage Skin
        2630746 to 253, // Celestial Damage Skin
        2630747 to 254, // Ash Damage Skin
        2630748 to 254, // Ash Damage Skin
        2630749 to 255, // Dawn Damage Skin
        2630750 to 255, // Dawn Damage Skin
        2630751 to 256, // Red Flame Damage Skin
        2630752 to 256, // Red Flame Damage Skin
        2630753 to 257, // Glory Guard Damage Skin
        2630754 to 257, // Glory Guard Damage Skin
        2630780 to 258, // Glory Guard Damage Skin
        2630969 to 259, // Nine-Tailed Fox Damage Skin
        2630970 to 259, // Nine-Tailed Fox Damage Skin
        2631091 to 260, // Happy new Year Damage Skin
        2631095 to 261, // Happy new Year Damage Skin
        2631097 to 262, // Blaze Damage Skin
        2631134 to 263, // Halloween Night Damage Skin
        2631135 to 263, // Halloween Night Damage Skin
        2631189 to 264, // Master Shadow Damage Skin
        2631183 to 265, // Mu Lung Dojo Conquer Damage Skin
        2631184 to 265, // Mu Lung Dojo Conquer Damage Skin
        2631401 to 266, // Lucky Seven Damage Skin
        2631402 to 266, // Lucky Seven Damage Skin
        2631451 to 267, // Paper Ribbon Damage Skin [U]
        2631452 to 267, // Paper Ribbon Damage Skin [U]
        2631471 to 268, // Royal Classic Damage Skin
        2631472 to 268, // Royal Classic Damage Skin
        2631492 to 269, // Stained Glass Damage Skin
        2631493 to 269, // Stained Glass Damage Skin
        2631610 to 270, // Adele Damage Skin
        2631611 to 270, // Adele Damage Skin
        2631797 to 273, // Wind Damage Skin
        2631798 to 273, // Wind Damage Skin
        2631814 to 274, // Cute Pink Bean Damage Skin
        2631815 to 274, // Cute Pink Bean Damage Skin
        2631884 to 275, //Color Light Damage Skin
        2631885 to 275, //Color Light Damage Skin
        2631892 to 276, // Crystal Gold Damage Skin
        2631893 to 276, // Crystal Gold Damage Skin
        2632123 to 277, // Awake Damage Skin (Unit) [U]
        2632124 to 277, // Awake Damage Skin (Unit) [U]
        2632281 to 278, // Arena Damage Skin
        2632282 to 278, // Arena Damage Skin
        2632287 to 279, // Forest of Tenacity [U]
        2632288 to 279, // Forest of Tenacity [U]
        2632348 to 280, // Cotton Candy Damage Skin (Unit) [U]
        2632350 to 280, // Cotton Candy Damage Skin (Unit) [U]
        2632429 to 281, // Autumn Sunset Damage Skin
        2632430 to 281, // Autumn Sunset Damage Skin
        2632544 to 282, // Returned Legend Damage Skin (Ver.3)
        2632452 to 282, // Returned Legend Damage Skin (Ver.3)
        2632497 to 283, // Frightful Night Damage Skin
        2632498 to 283, // Frightful Night Damage Skin
        2632711 to 284, // Yeti x Yeti Damage Skin
        2632712 to 284, // Yeti x Yeti Damage Skin
        5680862 to 285, // [BTS] Black Swan Damage Skin (Unit) [U]
        2632815 to 286, //Aurora Damage Skin
        2632816 to 286, //Aurora Damage Skin
        2632888 to 286, //Liquid Cat Damage Skin
        2632975 to 287, //2021 Twelve Branches Damage Skin
        2632976 to 287, //2021 Twelve Branches Damage Skin
        2633047 to 290, //Golden Damage Skin
        2633048 to 290, //Golden Damage Skin
        2633073 to 291, //Scorching Heat Damage Skin
        2633074 to 291, //Scorching Heat Damage Skin
        2633218 to 292, //Pink Bean Crayon Damage Skin
        2633219 to 292, //Pink Bean Crayon Damage Skin
        2633220 to 293, //Yeti Crayon Damage Skin
        2633221 to 293, //Yeti Crayon Damage Skin
        2633305 to 294, //Blooming Forest Damage Skin
        2633306 to 294, //Blooming Forest Damage Skin
        2633312 to 295, //Rock Spirit Damage Skin
        2633313 to 295, //Rock Spirit Damage Skin
        2633556 to 296, //Lara Damage Skin
        2633557 to 296, //Lara Damage Skin
        2633573 to 297, //Diamond Damage Skin
        2633574 to 297, //Diamond Damage Skin
        2633598 to 298, //Vintage Comc Book Damage Skin
        2633599 to 298, //Vintage Comc Book Damage Skin
        2633994 to 301, //Party Quest Damage Skin
        2633995 to 301, //Party Quest Damage Skin
        2634019 to 302, //Chu Chu Festival Damage Skin
        2634020 to 302, //Chu Chu Festival Damage Skin
        2634176 to 304, //Slime Damage Skin
        2634177 to 304, //Slime Damage Skin
        2634250 to 305, //Fantastic Item Damage Skin
        2634251 to 305, //Fantastic Item Damage Skin
        2432591 to 1000, // Cherry Blossoms Damage Skin
        2433269 to 1001, // Golden Damage Skin
        2433267 to 1002, // Blood Damage Skin
        2433268 to 1003, // Zombie Damage Skin
        2432803 to 1004, // Princess No Damage Skin (30-Days)
        2433270 to 1005, // Jett Damage Skin
        2433081 to 1006, // Halloween Damage Skin
        2433901 to 1007, // Azure Beasts of Fury Damage Skin
        2433113 to 1008, // Chinese Marshmallow Damage Skin
        2433038 to 1010, // Chalk Damage Skin
        2433252 to 1011, // Dragon's Fire Damage Skin
        2433251 to 1012, // Violetta's Charming Damage Skin
        2433183 to 1015, // Super Spooky Damage Skin
        2433184 to 1016, // Wicked Witch Damage Skin
        2433214 to 1017, // Noise Damage Skin
        2433182 to 1018, // Jack o' Lantern Damage Skin
        2433236 to 1019, // Chalk Damage Skin
        2433900 to 1020, // Night Sky Damage Skin
        2433902 to 1021, // Crimson Beasts of Fury Damage Skin
        2436721 to 1022, // Sheep Damage Skin
        2433588 to 1023, // Chinese Spring Fireworks Damage Skin
        2433907 to 1024, // Antique Fantasy Damage Skin
        2433906 to 1025, // Scribble Crush Damage Skin
        2433905 to 1026, // Heart Balloon Damage Skin
        2433904 to 1027, // Dried Out Damage Skin
        2433903 to 1028, // Lovely Damage Skin
        2435511 to 1029, // Remnant of the Goddess Damage Skin
        2433709 to 1030, // Moon Bunny Damage Skin
        2434081 to 1030, // Moon Bunny Damage Skin
        2433777 to 1031, // Black Heaven Damage Skin
        2433775 to 1032, // Orchid Damage Skin
        2433776 to 1033, // Lotus Damage Skin
        2433828 to 1034, // White Heaven Sun Damage Skin
        2433829 to 1035, // White Heaven Rain Damage Skin
        2433830 to 1036, // White Heaven Rainbow Damage Skin
        2433831 to 1037, // White Heaven Snow Damage Skin
        2433832 to 1038, // White Heaven Lightning Damage Skin
        2433833 to 1039, // White Heaven Wind Damage Skin
        2433883 to 1040, // Earth Day Damage Skin
        2434004 to 1041, // Alishan Damage Skin
        2434147 to 1042, // Irena's Band Damage Skin
        2434157 to 1043, // Damien's Band Damage Skin
        2434375 to 1045, // Bonfire Damage Skin
        2434374 to 1048, // Autumn Festival Full Moon Damage Skin
        2434499 to 1049, // Autumn Festival Fireworks Damage Skin
        2434601 to 1050, // Invisible Damage Skin
        2435516 to 1050, // Invisible Damage Skin
        2438756 to 1050, // Invisible Damage Skin
        2434533 to 1051, // Blood Damage Skin
        2434534 to 1052, // Zombie Damage Skin
        2434544 to 1053, // Kanna Damage Skin
        2434545 to 1054, // Hayato Damage Skin
        2434570 to 1056, // Tot's Damage Skin
        2434619 to 1057, // Nine-Tailed Fox Damage Skin
        2434662 to 1058, // Jelly Bean Damage Skin
        2434663 to 1059, // Donut Damage Skin
        2434664 to 1060, // Soft Serve Damage Skin
        2434868 to 1062, // Christmas Lights Damage Skin
        2434871 to 1063, // Chess Damage Skin
        2434873 to 1064, // Secret Damage Skin_Music
        2435380 to 1065, // Math Symbol Damage Skin
        2434877 to 1066, // Secret Damage Skin_Special Character
        2435382 to 1067, // Secret Question Mark Damage Skin
        2434817 to 1068, // Cube Damage Skin
        2434818 to 1069, // One Winter Night Damage Skin
        2435374 to 1070, // Monkey Damage Skin
        2435194 to 1075, // Crimson Knight Damage Skin
        2435195 to 1076, // Corrupted Magician Damage Skin
        2435193 to 1077, // Krakian Damage Skin
        2435523 to 1078, // Chocolate Damage Skin
        2435196 to 1079, // Crow Damage Skin
        2435522 to 1079, // Crow Damage Skin
        2436025 to 1079, // Crow Damage Skin
        2435213 to 1080, // Antellion Damage Skin
        2435335 to 1081, // Candles Damage Skin
        2435336 to 1082, // Cupcakes Damage Skin
        2435486 to 1083, // TuTu Damage Skin
        2435487 to 1084, // Nenne Damage Skin
        2435488 to 1085, // Lingling Damage Skin
        2435489 to 1086, // Sheriff Damage Skin
        2435548 to 1087, // null
        2435549 to 1088, // null
        2435542 to 1089, // null
        2435543 to 1090, // Epic Lulz Damage Skin
        2435544 to 1091, // null
        2435545 to 1092, // Summer Damage Skin
        2435546 to 1093, // Blaster Damage Skin
        2435568 to 1094, // Heroes Shade Damage Skin
        2435565 to 1095, // Heroes Aran Damage Skin
        2435566 to 1096, // Heroes Luminous Damage Skin
        2435567 to 1097, // Heroes Evan Damage Skin
        2435673 to 1098, // Cygnus Water Warrior Damage Skin
        2435674 to 1099, // Resistance Water Warrior Damage Skin
        2435802 to 1100, // Dragon Fireworks Damage Skin
        2435905 to 1114, // Cat Paw Damage Skin
        2435906 to 1115, // Cat Face Damage Skin
        2435907 to 1116, // null
        2435908 to 1117, // null
        2435948 to 1118, // Halloween Town Damage Skin
        2435949 to 1119, // Too Spooky Damage Skin
        2435950 to 1120, // Floofy Bichon Damage Skin
        2435951 to 1121, // null
        2435952 to 1122, // null
        2435953 to 1123, // null
        2435954 to 1124, // Masque's Puzzle Damage Skin
        2435955 to 1125, // Wandering Soul Damage Skin
        2435956 to 1126, // War of Roses Damage Skin
        2435957 to 1127, // Snow Monster Damage Skin
        2436089 to 1132, // Highlighter Damage Skin
        2436132 to 1133, // Prism Damage Skin
        2436133 to 1134, // Chick Damage Skin
        2436134 to 1135, // null
        2436136 to 1136, // 'Magical' Bottle for Souls
        2436227 to 1140, // Lucid Butterfly Damage Skin (30 Day)
        2436228 to 1141, // Lucid Butterfly Damage Skin
        2436229 to 1142, // Cozy Christmas Damage Skin (30 Day)
        2436230 to 1143, // Cozy Christmas Damage Skin
        2436300 to 1144, // Sweetheart Choco Damage Skin
        2438252 to 1159, // Spades Damage Skin
        2438807 to 1159, // Spades Damage Skin
        2435840 to 1160, // Gilded Damage Skin
        2438253 to 1160, // Gilded Damage Skin
        2438808 to 1160, // Gilded Damage Skin
        2435841 to 1161, // Batty Damage Skin
        2438809 to 1161, // Batty Damage Skin
        2432803 to 1186, // Princess No Damage Skin (30-Days)
        2432804 to 1186, // Princess No Damage Skin (Permanent)
        2438201 to 1186, // Princess No Damage Skin
        2438747 to 1186, // Princess No Damage Skin
        2436474 to 1230, // XOXO Damage Skin
        2436475 to 1231, // Full of Hearts Damage Skin
        2436476 to 1232, // Full of Stars Damage Skin
        2436477 to 1233, // XOXO Damage Skin (30 Day)
        2436478 to 1234, // Full of Hearts Damage Skin (30 Day)
        2436479 to 1235, // Full of Stars Damage Skin (30 Day)
        2436563 to 1236, // Rocket Damage Skin
        2436651 to 1237, // Ink Damage Skin
        2436652 to 1238, // Ink Damage Skin (30 Day)
        2436653 to 1239, // Reverse Damage Skin
        2438814 to 1239, // Reverse Damage Skin
        2436654 to 1240, // Reverse Damage Skin (30 Day)
        2631750 to 1240, // Reverse Damage Skin
        2436655 to 1241, // Neon Easter Egg Damage Skin
        2436656 to 1242, // Neon Easter Egg Damage Skin (30 Day)
        2438815 to 1242, // Neon Easter Egg Damage Skin
        2436657 to 1243, // Watercolor Damage Skin
        2436658 to 1244, // Watercolor Damage Skin (30 Day)
        2438816 to 1244, // Watercolor Damage Skin
        2436643 to 1245, // Color Pop Damage Skin
        2436644 to 1246, // Color Pop Damage Skin (30 Day)
        2436645 to 1247, // Intense Damage Skin
        2436646 to 1248, // Intense Damage Skin (30 Day)
        2439093 to 1248, // Intense Damage Skin
        2434601 to 1249, // Invisible Damage Skin
        2435516 to 1249, // Invisible Damage Skin
        2438756 to 1249, // Invisible Damage Skin
        2436740 to 1250, // Japanese Kanji Character Damage Skin
        2436741 to 1251, // Chinese Text Damage Skin (30 Day)
        2438818 to 1251, // Japanese Kanji Character Damage Skin
        2436742 to 1252, // Chinese Text Damage Skin
        2436743 to 1253, // Chinese Text Damage Skin (30 Day)
        2438819 to 1253, // Chinese Text Damage Skin
        2438820 to 1253, // Chinese Text Damage Skin
        2436744 to 1254, // Chinese Text Damage Skin
        2436745 to 1255, // Chinese Text Damage Skin (30 Day)
        2436746 to 1256, // Roman Numeral Damage Skin
        2436747 to 1257, // Roman Numeral Damage Skin (30 Day)
        2438821 to 1257, // Roman Numeral Damage Skin
        2436748 to 1258, // Knife Wound Damage Skin
        2436749 to 1259, // Knife Wound Damage Skin (30 Day)
        2438822 to 1259, // Knife Wound Damage Skin
        2436808 to 1260, // Aspire Industries Damage Skin
        2436830 to 1261, // Gifts of the Ryuul Damage Skin
        2436831 to 1262, // Petal Damage Skin
        2437005 to 1262, // Petal Damage Skin
        2436832 to 1263, // aa
        2438825 to 1263, // Petal Damage Skin
        2436831 to 1266, // Petal Damage Skin
        2437005 to 1266, // Petal Damage Skin
        2438825 to 1266, // Petal Damage Skin
        2437049 to 1267, // Summer Sands Damage Skin
        2437050 to 1268, // Summer Sands Damage Skin (30 Day)
        2438827 to 1268, // Summer Sands Damage Skin
        2437051 to 1269, // Tropical Sunset Damage Skin
        2437052 to 1270, // Tropical Sunset Damage Skin (30 Day)
        2438828 to 1270, // Tropical Sunset Damage Skin
        2436984 to 1271, // Treasures of Eluna Damage Skin
        2436986 to 1272, // null
        2437166 to 1273, // Note Damage Skin
        2437167 to 1274, // Note Damage Skin (30 Day)
        2438830 to 1274, // Note Damage Skin
        2437168 to 1275, // Crayon Damage Skin
        2437169 to 1276, // Crayon Damage Skin (30 Day)
        2438831 to 1276, // Crayon Damage Skin
        2437268 to 1277, // Maple Damage Skin
        2437269 to 1278, // Maple Damage Skin (30 Day)
        2438832 to 1278, // Maple Damage Skin
        2437270 to 1279, // Embroidery Damage Skin
        2437271 to 1280, // Embroidery Damage Skin (30 Day)
        2438833 to 1280, // Embroidery Damage Skin
        2437274 to 1281, // Dice Master Damage Skin
        2438834 to 1281, // Dice Master Damage Skin
        2437484 to 1286, // Custom Kitty Damage Skin
        2438148 to 1287, // Kitty Face Damage Skin
        2438149 to 1287, // Kitty Face Damage Skin
        2437488 to 1288, // Ribbon Damage Skin
        2438839 to 1288, // Ribbon Damage Skin
        2437489 to 1289, // Ribbon Damage Skin (30 Day)
        2437490 to 1290, // Acorn Damage Skin
        2438840 to 1291, // Acorn Damage Skin
        2437521 to 1292, // Christmas Cane Damage Skin
        2437522 to 1293, // Christmas Cane Damage Skin (30 Day)
        2438841 to 1293, // Christmas Cane Damage Skin
        2437523 to 1294, // Snow Crystal Damage Skin
        2437524 to 1295, // Snow Crystal Damage Skin (30 Day)
        2438842 to 1295, // Snow Crystal Damage Skin
        2436084 to 1298, // Unyielding Fury Damage Skin
        2437708 to 1298, // Unyielding Fury Damage Skin
        2438266 to 1298, // Unyielding Fury Damage Skin
        2436103 to 1299, // Gilded Moonlight Damage Skin
        2438158 to 1299, // Gilded Moonlight Damage Skin
        2438267 to 1299, // Gilded Moonlight Damage Skin
        2437700 to 1300, // Kaleidoscope Damage Skin
        2437701 to 1301, // Kaleidoscope Damage Skin (30 Day)
        2438843 to 1301, // Kaleidoscope Damage Skin
        2437702 to 1302, // Winter Night Damage Skin
        2438150 to 1302, // Winter Night Damage Skin
        2437703 to 1303, // Winter Night Skin (30 Day)
        2438151 to 1303, // Winter Night Damage Skin
        2438265 to 1304, // Twilight Damage Skin
        2436083 to 1304, // Twilight Damage Skin
        2437707 to 1304, // Twilight Damage Skin
        2436084 to 1305, // Unyielding Fury Damage Skin
        2437708 to 1305, // Unyielding Fury Damage Skin
        2438266 to 1305, // Unyielding Fury Damage Skin
        2436085 to 1306, // Chestnut Damage Skin
        2437709 to 1306, // Chestnut Damage Skin
        2438264 to 1306, // Chestnut Damage Skin
        2433588 to 1307, // Chinese Spring Fireworks
        2433568 to 1308, // Lovely Damage Skin
        2433903 to 1308, // Lovely Damage Skin
        2435456 to 1308, // Lovely Damage Skin
        2437711 to 1308, // Lovely Damage Skin
        2438239 to 1308, // Lovely Damage Skin
        2434390 to 1309, // Teddy Damage Skin
        2436099 to 1309, // Teddy Damage Skin
        2437712 to 1309, // Teddy Damage Skin
        2436951 to 1310, // Constellation Damage Skin
        2437768 to 1310, // Constellation Damage Skin
        2438295 to 1310, // Constellation Damage Skin
        2438298 to 1311, // Solar Eclipse Damage Skin
        2437022 to 1311, // Solar Eclipse Damage Skin
        2437769 to 1311, // Solar Eclipse Damage Skin
        2437856 to 1312, // Frigid Ice Damage Skin
        2437164 to 1313, // Cadena Damage Skin
        2438032 to 1313, // Cadena Damage Skin
        2438302 to 1313, // Cadena Damage Skin
        2438925 to 1313, // Cadena Damage Skin
        2437490 to 1314, // Acorn Damage Skin
        2438840 to 1314, // Acorn Damage Skin
        2438085 to 1315, // Hong Bao Damage Skin
        2438848 to 1315, // Hong Bao Damage Skin
        2438086 to 1316, // Nyen Damage Skin
        2438849 to 1316, // Nyen Damage Skin
        2438087 to 1317, // Vengeful Nyen Damage Skin
        2438850 to 1317, // Vengeful Nyen Damage Skin
        2438088 to 1318, // Zodiac Dog Damage Skin
        2438851 to 1318, // Zodiac Dog Damage Skin
        2438089 to 1319, // Red-Orange Damage Skin
        2438852 to 1319, // Red-Orange Damage Skin
        2438347 to 1320, // Tweed Damage Skin
        2438853 to 1320, // Tweed Damage Skin
        2438348 to 1321, // Baseball Jacket Damage Skin
        2438854 to 1321, // Baseball Jacket Damage Skin
        2438467 to 1322, // Graffiti Damage Skin
        2438855 to 1322, // Graffiti Damage Skin
        2438469 to 1323, // Skull Damage Skin
        2438856 to 1323, // Skull Damage Skin
        2438471 to 1324, // Valentine's Day Damage Skin
        2438857 to 1324, // Valentine's Day Damage Skin
        2438473 to 1325, // White Chocolate Damage Skin
        2438858 to 1325, // White Chocolate Damage Skin
        2438477 to 1326, // Pastel Easter Egg Damage Skin
        2438859 to 1326, // Pastel Easter Egg Damage Skin
        2438592 to 1327, // Round 'n' Round Damage Skin
        2438860 to 1327, // Round 'n' Round Damage Skin
        2438594 to 1328, // Garden Damage Skin
        2438861 to 1328, // Garden Damage Skin
        2438596 to 1329, // Cake Icing Damage Skin
        2438862 to 1329, // Cake Icing Damage Skin
        2438655 to 1331, // Golden Damage Skin
        2438863 to 1331, // Golden Damage Skin
        2438659 to 1332, // Stamp Damage Skin
        2438864 to 1332, // Stamp Damage Skin
        2438661 to 1333, // Mustache Damage Skin
        2438865 to 1333, // Mustache Damage Skin
        2438671 to 1337, // High Noon Damage Skin
        2438869 to 1337, // High Noon Damage Skin
        2438918 to 1339, // Droplet Damage Skin
        2438929 to 1339, // Droplet Damage Skin
        2438920 to 1340, // Gummy Bear Damage Skin
        2438930 to 1340, // Gummy Bear Damage Skin
        2438931 to 1341, // 14th Anniversary Damage Skin
        2438927 to 1342, // Surfing Damage Skin
        2438928 to 1343, // Sweet Peach Damage Skin
        2439155 to 1345, // Abrup's Snowstorm Damage Skin
        2439156 to 1345, // Abrup's Snowstorm Damage Skin
        2439157 to 1345, // Abrup's Snowstorm Damage Skin
        2439158 to 1346, // Fembris Damage Skin
        2439163 to 1346, // Fembris Damage Skin
        2439164 to 1346, // Fembris Damage Skin
        2439167 to 1347, // Frostflail Yeti
        2439129 to 1348, // Summer Sea Damage Skin
        2439130 to 1348, // Summer Sea Damage Skin
        2439132 to 1349, // Popsicle Damage Skin
        2439133 to 1349, // Popsicle Damage Skin
        2439373 to 1351, // Bitty Baby Feet Damage Skin
        2439374 to 1351, // Bitty Baby Feet Damage Skin
        2439376 to 1352, // Pink Princess Damage Skin
        2439377 to 1352, // Pink Princess Damage Skin
        2439441 to 1353, // Custom Puppy Damage Skin
        2439442 to 1353, // Custom Puppy Damage Skin
        2439521 to 1354, // 8-Bit Damage Skin
        2439523 to 1354, // 8-Bit Damage Skin
        2439551 to 1355, // Devil Font Damage Skin
        2439552 to 1355, // Devil Font Damage Skin
        2439554 to 1356, // Trick or Treat Damage Skin
        2439555 to 1356, // Trick or Treat Damage Skin
        2439697 to 1358, // 3D Effect Damage Skin
        2439698 to 1358, // 3D Effect Damage Skin
        2439700 to 1359, // Black Damage Skin
        2439701 to 1359, // Black Damage Skin
        2439800 to 1362, // Jolly Holiday Damage Skin
        2439801 to 1362, // Jolly Holiday Damage Skin
        2439805 to 1363, // Golden Tinsel Damage Skin
        2439806 to 1363, // Golden Tinsel Damage Skin
        2439894 to 1364, // Lunar New Year Damage Skin
        2439895 to 1364, // Lunar New Year Damage Skin
        2439897 to 1365, // Valentine Damage Skin
        2439898 to 1365, // Valentine Damage Skin
        2439875 to 1366, // New Year Message Damage Skin
        2439876 to 1367, // New Year Golden Piggy Damage Skin
        2630153 to 1368, // Coral Reef Damage Skin
        2630154 to 1368, // Coral Reef Damage Skin
        2630156 to 1369, // Shimmerlight Damage Skin
        2630157 to 1369, // Shimmerlight Damage Skin
        2630301 to 1370, // Bunny Blossom Damage Skin
        2630302 to 1370, // Bunny Blossom Damage Skin
        2630304 to 1371, // Rock Spirit Damage Skin
        2630305 to 1371, // Rock Spirit Damage Skin
        2630390 to 1372, // Bingo Damage Skin
        2630391 to 1372, // Bingo Damage Skin
        2630393 to 1373, // Momentum Damage Skin
        2630394 to 1373, // Momentum Damage Skin
        2630446 to 1374, // Cold Drink Damage Skin
        2630447 to 1374, // Cold Drink Damage Skin
        2630449 to 1375, // Watermelon Symbol Damage Skin
        2630450 to 1375, // Watermelon Symbol Damage Skin
        2630528 to 1376, // Superstar Pink Bean Damage Skin
        2630529 to 1376, // Superstar Pink Bean Damage Skin
        2630542 to 1377, // Kanna Reborn Damage Skin
        2630543 to 1377, // Kanna Reborn Damage Skin
        2630589 to 1380, // Starry Light Damage Skin
        2630590 to 1380, // Starry Light Damage Skin
        2630586 to 1381, // Lightbulb Damage Skin
        2630587 to 1381, // Lightbulb Damage Skin
        2630769 to 1382, // Scribbled Note Damage Skin
        2630770 to 1382, // Scribbled Note Damage Skin
        2630772 to 1383, // Firework Burst Damage Skin
        2630773 to 1383, // Firework Burst Damage Skin
        2630837 to 1386, // Ghoulish Goo Damage Skin
        2630838 to 1386, // Ghoulish Goo Damage Skin
        2630840 to 1387, // Bubble Pop Damage Skin
        2630841 to 1387, // Bubble Pop Damage Skin
        2631034 to 1388, // Sealing Wax Damage Skin
        2631035 to 1388, // Sealing Wax Damage Skin
        2631037 to 1389, // Modern Art Damage Skin
        2631038 to 1389, // Modern Art Damage Skin
        2631149 to 1390, // Sparkles Damage Skin
        2631150 to 1390, // Sparkles Damage Skin
        2631153 to 1391, // Snow-capped Damage Skin
        2631390 to 1393, // Snowy Mouse Damage Skin
        2631391 to 1393, // Snowy Mouse Damage Skin
        2631423 to 1394, // Showa Town Damage Skin
        2631424 to 1394, // Showa Town Damage Skin
        2631425 to 1394, // Showa Town Damage Skin (30 Day)
        2631426 to 1395, // Ninja Castle Damage Skin
        2631427 to 1395, // Ninja Castle Damage Skin
        2631428 to 1395, // Ninja Castle Damage Skin (30 Day)
        2631484 to 1396, // Error Message Damage Skin
        2631485 to 1397, // Glitch Damage Skin
        2631513 to 1398, // Fire Raccoon Damage Skin
        2631514 to 1398, // Fire Raccoon Damage Skin
        2631477 to 1399, // Kaboom! Damage Skin
        2631478 to 1399, // Kaboom! Damage Skin
        2631479 to 1399, // Kaboom! Damage Skin (30 Day)
        2631480 to 1400, // Sweets Damage Skin
        2631481 to 1400, // Sweets Damage Skin
        2631482 to 1400, // Sweets Damage Skin (30 Day)
        2631627 to 1401, // Extravagameza Damage Skin
        2631654 to 1402, // Golden Damage Skin
        2631655 to 1402, // Golden Damage Skin
        2631657 to 1403, // Easter Cookie Damage Skin
        2631658 to 1403, // Easter Cookie Damage Skin
        2631752 to 1404, // Summer Seashell Damage Skin
        2631753 to 1404, // Summer Seashell Damage Skin
        2631786 to 1407, // Maple Welcome Damage Skin
        2631794 to 1407, // Maple Welcome Damage Skin
        2631825 to 1408, // Chug Boat Damage Skin
        2631826 to 1408, // Chug Boat Damage Skin
        2631828 to 1409, // Old Newspaper Damage Skin
        2631829 to 1409, // Old Newspaper Damage Skin
        2631929 to 1410, // Sticker Banner Damage Skin
        2631930 to 1410, // Sticker Banner Damage Skin
        2631932 to 1411, // Pastel Animal Damage Skin
        2631933 to 1411, // Pastel Animal Damage Skin
        2632009 to 1413, // Oda Damage Skin
        2632010 to 1414, // Sakuno Damage Skin
        2632011 to 1415, // Mitsuhide Damage Skin
        2632012 to 1415, // Mitsuhide Damage Skin
        2631991 to 1416, // Beads Damage Skin
        2631992 to 1416, // Beads Damage Skin
        2631994 to 1417, // Cactus Damage Skin
        2631995 to 1417, // Cactus Damage Skin
        2632184 to 1418, // Thumbs Up Damage Skin
        2632185 to 1418, // Thumbs Up Damage Skin
        2632187 to 1419, // Autumn Leaves Damage Skin
        2632188 to 1419, // Autumn Leaves Damage Skin
        2632209 to 1421, // Cappuccino Damage Skin
        2632210 to 1421, // Cappuccino Damage Skin
        2632212 to 1422, // Halloween Spider Damage Skin
        2632213 to 1422, // Halloween Spider Damage Skin
        2632371 to 1423, // Maplemas Ornament Damage Skin
        2632374 to 1424, // Snowstorm Damage Skin
        2632268 to 1426, // Basic Damage Skin (Unit) [U]
        2632274 to 1426, // Basic Damage Skin (Unit) [U]
        2632736 to 1427, // Candle Damage Skin
        2632739 to 1428, // Cotton Ball Damage Skin
        2632742 to 1429, // Dairy Cow Damage Skin
        2632745 to 1430, // Nostalgia Damage Skin
        2632964 to 1432, // Flower Garden Damage Skin
        2632967 to 1433, // Honey Bee Damage Skin
        2632998 to 1434, // Maple Cafe on a Spring Day Damage Skin
        2633052 to 1435, // Arabian Nights Damage Skin
        2633053 to 1435, // Arabian Nights Damage Skin
        2633055 to 1436, // Lotus Flower Damage Skin
        2633056 to 1436, // Lotus Flower Damage Skin
        2633265 to 1437, // Random Style Damage Skin
        2633266 to 1437, // Random Style Damage Skin
        2633268 to 1438, // Event Ticket Damage Skin
        2633269 to 1438, // Event Ticket Damage Skin
        2633277 to 1440, // Wings Damage Skin
        2633354 to 1441, // Goo Damage Skin
        2633428 to 1441, // Goo Damage Skin
        2633441 to 1441, // Goo Damage Skin
        2633364 to 1442, // Goo Damage Skin
        2633442 to 1442, // Goo Damage Skin
        2633382 to 1443, // Kain Damage Skin
        2633421 to 1443, // Kain Damage Skin
        2633475 to 1444, // Desert Sunset Damage Skin
        2633476 to 1444, // Desert Sunset Damage Skin
        2633478 to 1445, // Desert Oasis Damage Skin
        2633479 to 1445, // Desert Oasis Damage Skin
        2633729 to 1449, // Stamp Damage Skin
        2633730 to 1449, // Stamp Damage Skin
        2633732 to 1450, // Full Moon Lantern Damage Skin
        2633733 to 1450, // Full Moon Lantern Damage Skin
        2633812 to 1451, // Spooky Stencil Damage Skin
        2633813 to 1451, // Spooky Stencil Damage Skin
        2633815 to 1452, // Defeated Damage Skin
        2633816 to 1452, // Defeated Damage Skin
        2633818 to 1453, // Cute Halloween Damage Skin
        2633819 to 1453, // Cute Halloween Damage Skin
        2633821 to 1454, // Autumn Damage Skin
        2633822 to 1454, // Autumn Damage Skin
        2634061 to 1456, // Mistletoe Damage Skin
        2634062 to 1456, // Mistletoe Damage Skin
        2634064 to 1457, // Holiday Snowman Damage Skin
        2634065 to 1457, // Holiday Snowman Damage Skin
        2634150 to 1459, // Macaroon Damage Skin
        2634151 to 1459, // Macaroon Damage Skin
        2634153 to 1460, // Black Tiger Damage Skin
        2634154 to 1460, // Black Tiger Damage Skin
        2634262 to 1462, // Wild Heart Damage Skin
        2634263 to 1462, // Wild Heart Damage Skin
        2634406 to 1463, // Easter Bunny Hunt Damage Skin
        2634407 to 1463, // Easter Bunny Hunt Damage Skin
        2634409 to 1464, // Raindrop Damage Skin
        2634410 to 1464, // Raindrop Damage Skin
        // endregion Auto-generated Damage Skin Map
    )

    private val SCRIPT_ITEM_SKINS: Supplier<Map<Int, Int>> = DataTable.cached("damage-skin-items-272") { t ->
        t.rows().stream().collect(Collectors.toUnmodifiableMap({ r -> r.i("item") }, { r -> r.i("skin") }))
    }

    @JvmStatic
    fun getFirstItemIdByDmgSkinId(dmgSkinId: Int): Int =
        damageSkin.entries.stream().filter { ds -> ds.value == dmgSkinId }.map { it.key }.findFirst().orElse(0)

    /** Tradable damage skin item per skin (resources/data/damage-skin-items.tsv, made from the v272 data). */
    private val TRADEABLE_ITEMS: Supplier<Map<Int, Int>> = DataTable.cached("damage-skin-items") { table ->
        val bySkin: MutableMap<Int, Int> = HashMap()
        for (row in table.rows()) {
            bySkin[row.i("skin")] = row.i("item")
        }
        bySkin
    }

    /**
     * A damage skin item that can be traded (Item.wz info/tradeBlock unset), for the extraction coupon: it turns the
     * skin in use back into an item. The table prefers the 24381xx-2439093 "Damage Skin" set and permanent items.
     *
     * @return the item id, or 0 when this skin only exists on untradable items
     */
    @JvmStatic
    fun getTradeableItemIdByDmgSkinId(dmgSkinId: Int): Int = TRADEABLE_ITEMS.get().getOrDefault(dmgSkinId, 0)

    /**
     * The damage skin of an item: Item.wz info/damageSkinID first, then the script-only skin items of
     * resources/data/damage-skin-items-272.tsv, else the table above.
     */
    @JvmStatic
    fun getDamageSkinIdByItemId(itemId: Int): Int {
        val ii = if (itemId / 1000000 == 2) ItemData.getItemInfoByID(itemId) else null
        if (ii != null && ii.getDamageSkinId() >= 0) {
            return ii.getDamageSkinId()
        }
        val scriptItemSkin = SCRIPT_ITEM_SKINS.get()[itemId]
        return scriptItemSkin ?: damageSkin.getOrDefault(itemId, -1)
    }

    private val PERIOD_DAYS: Supplier<Map<Int, Int>> = DataTable.cached("damage-skin-periods-272") { t ->
        t.rows().stream().collect(Collectors.toUnmodifiableMap({ r -> r.i("item") }, { r -> r.i("days") }))
    }

    /** Days the skin an item gives lasts, as its String.wz desc says; 0 for a permanent skin. */
    @JvmStatic
    fun periodDays(itemId: Int): Int = PERIOD_DAYS.get().getOrDefault(itemId, 0)

    /** The Install items the v272 client applies to the separate damage skin slot (MVP skins, Install/0313.img). */
    const val SEPARATE_SLOT_ITEM_FIRST = 3130000
    const val SEPARATE_SLOT_ITEM_END = 3140000

    /**
     * An item for the separate damage skin slot: the v272 client sends its damage skin request type 3 (Req_ActiveUnit,
     * sender 0x1460A3510) only for items 3130000..3139999 (item - 0x2fc290 < 0x2710), the MVP skins such as
     * 3130000 MVP Special and 3130004 MVP Basic (Unit). They stay in the inventory and are toggled on and off.
     * The Consume damage skin items with no script ("(Unit)", "(Symbol)" and plain ones, 0274.img) are not: the client
     * sends them as USER_DAMAGE_SKIN_ITEM_REPLACE_REQUEST (sender 0x145F25160) to replace the regular skin.
     */
    @JvmStatic
    fun isSeparateSlotSkinItem(itemId: Int): Boolean {
        if (itemId < SEPARATE_SLOT_ITEM_FIRST || itemId >= SEPARATE_SLOT_ITEM_END) {
            return false
        }
        val ii = ItemData.getItemInfoByID(itemId)
        return ii != null && ii.getDamageSkinId() >= 0
    }

    @JvmStatic
    fun isHandledDamageSkinItemId(itemId: Int): Boolean = getDamageSkinIdByItemId(itemId) >= 0

    @JvmStatic
    fun getRandomDamageSkinItemId(): Int {
        val dmgSkinList: List<Int> = damageSkin.entries.stream()
            .filter { entry -> entry.key != -1 }
            .map { it.value }
            .collect(Collectors.toList())
        val randomDmgSkinId = Util.getRandomFromCollection(dmgSkinList.toTypedArray())!!
        return getFirstItemIdByDmgSkinId(randomDmgSkinId)
    }
}
