package net.swordie.ms.constants

import net.swordie.ms.enums.BaseStat
import net.swordie.ms.loaders.StringData
import net.swordie.ms.util.Util
import java.util.EnumMap
import java.util.TreeSet

/**
 * The official Soul Weapon values.
 *
 * Normal souls: the bonus potential each soul gives, as written in its own description (String.wz/Consume.img, e.g.
 * "Clever Crimson Queen Soul: Bonus Potential: INT +24"). The server used Item.wz ItemOption levels from the weapon's
 * level instead, which gave other numbers (and some souls a random line).
 *
 * Magnificent souls: one of seven lines, chosen when the soul is applied, with values by the boss's tier (StrategyWiki,
 * MapleStory/Soul_Weapon); the tier comes from the boss's normal souls (STR +10 B, +12 B+, +15 A, +18/+20 S, +20 with
 * ATT +5 SS, +24 SSS).
 *
 * Generated from the v232 WZ data.
 */
object SoulWeaponData {

    // ------------------------------------------------------------------------------------------- normal souls

    /** A normal soul's bonus potential: one value for each stat its description names. */
    private fun stats(value: Int, vararg stats: BaseStat): Map<BaseStat, Double> {
        val map = EnumMap<BaseStat, Double>(BaseStat::class.java)
        for (s in stats) {
            map[s] = value.toDouble()
        }
        return map
    }

    private val NORMAL: Map<Int, Map<BaseStat, Double>> = mapOf(
        2591010 to stats(3, BaseStat.str),
        2591011 to stats(3, BaseStat.dex),
        2591012 to stats(3, BaseStat.inte),
        2591013 to stats(3, BaseStat.luk),
        2591014 to stats(150, BaseStat.mhp),
        2591015 to stats(150, BaseStat.mmp),
        2591016 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591017 to stats(3, BaseStat.str),
        2591018 to stats(3, BaseStat.dex),
        2591019 to stats(3, BaseStat.inte),
        2591020 to stats(3, BaseStat.luk),
        2591021 to stats(150, BaseStat.mhp),
        2591022 to stats(150, BaseStat.mmp),
        2591023 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591024 to stats(5, BaseStat.str),
        2591025 to stats(5, BaseStat.dex),
        2591026 to stats(5, BaseStat.inte),
        2591027 to stats(5, BaseStat.luk),
        2591028 to stats(200, BaseStat.mhp),
        2591029 to stats(200, BaseStat.mmp),
        2591030 to stats(3, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591031 to stats(5, BaseStat.str),
        2591032 to stats(5, BaseStat.dex),
        2591033 to stats(5, BaseStat.inte),
        2591034 to stats(5, BaseStat.luk),
        2591035 to stats(200, BaseStat.mhp),
        2591036 to stats(200, BaseStat.mmp),
        2591037 to stats(3, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591038 to stats(7, BaseStat.str),
        2591039 to stats(7, BaseStat.dex),
        2591040 to stats(7, BaseStat.inte),
        2591041 to stats(7, BaseStat.luk),
        2591042 to stats(300, BaseStat.mhp),
        2591043 to stats(300, BaseStat.mmp),
        2591044 to stats(5, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591045 to stats(10, BaseStat.str),
        2591046 to stats(10, BaseStat.dex),
        2591047 to stats(10, BaseStat.inte),
        2591048 to stats(10, BaseStat.luk),
        2591049 to stats(7, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591050 to stats(3, BaseStat.pad),
        2591051 to stats(3, BaseStat.mad),
        2591052 to stats(400, BaseStat.mhp),
        2591053 to stats(5, BaseStat.ied),
        2591054 to stats(5, BaseStat.bd),
        2591055 to stats(20, BaseStat.str),
        2591056 to stats(20, BaseStat.dex),
        2591057 to stats(20, BaseStat.inte),
        2591058 to stats(20, BaseStat.luk),
        2591059 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591060 to stats(5, BaseStat.pad),
        2591061 to stats(5, BaseStat.mad),
        2591062 to stats(800, BaseStat.mhp),
        2591063 to stats(5, BaseStat.ied),
        2591064 to stats(5, BaseStat.bd),
        2591065 to stats(15, BaseStat.str),
        2591066 to stats(15, BaseStat.dex),
        2591067 to stats(15, BaseStat.inte),
        2591068 to stats(15, BaseStat.luk),
        2591069 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591070 to stats(4, BaseStat.pad),
        2591071 to stats(4, BaseStat.mad),
        2591072 to stats(600, BaseStat.mhp),
        2591073 to stats(5, BaseStat.ied),
        2591074 to stats(5, BaseStat.bd),
        2591075 to stats(24, BaseStat.str),
        2591076 to stats(24, BaseStat.dex),
        2591077 to stats(24, BaseStat.inte),
        2591078 to stats(24, BaseStat.luk),
        2591079 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591080 to stats(6, BaseStat.pad),
        2591081 to stats(6, BaseStat.mad),
        2591082 to stats(960, BaseStat.mhp),
        2591089 to stats(3, BaseStat.str),
        2591090 to stats(3, BaseStat.dex),
        2591091 to stats(3, BaseStat.inte),
        2591092 to stats(3, BaseStat.luk),
        2591093 to stats(150, BaseStat.mhp),
        2591094 to stats(150, BaseStat.mmp),
        2591095 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591096 to stats(3, BaseStat.str),
        2591097 to stats(3, BaseStat.dex),
        2591098 to stats(3, BaseStat.inte),
        2591099 to stats(3, BaseStat.luk),
        2591100 to stats(150, BaseStat.mhp),
        2591101 to stats(150, BaseStat.mmp),
        2591102 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591103 to stats(5, BaseStat.str),
        2591104 to stats(5, BaseStat.dex),
        2591105 to stats(5, BaseStat.inte),
        2591106 to stats(5, BaseStat.luk),
        2591107 to stats(200, BaseStat.mhp),
        2591108 to stats(200, BaseStat.mmp),
        2591109 to stats(3, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591110 to stats(5, BaseStat.str),
        2591111 to stats(5, BaseStat.dex),
        2591112 to stats(5, BaseStat.inte),
        2591113 to stats(5, BaseStat.luk),
        2591114 to stats(200, BaseStat.mhp),
        2591115 to stats(200, BaseStat.mmp),
        2591116 to stats(3, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591117 to stats(7, BaseStat.str),
        2591118 to stats(7, BaseStat.dex),
        2591119 to stats(7, BaseStat.inte),
        2591120 to stats(7, BaseStat.luk),
        2591121 to stats(300, BaseStat.mhp),
        2591122 to stats(300, BaseStat.mmp),
        2591123 to stats(5, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591124 to stats(10, BaseStat.str),
        2591125 to stats(10, BaseStat.dex),
        2591126 to stats(10, BaseStat.inte),
        2591127 to stats(10, BaseStat.luk),
        2591128 to stats(7, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591129 to stats(3, BaseStat.pad),
        2591130 to stats(3, BaseStat.mad),
        2591131 to stats(400, BaseStat.mhp),
        2591132 to stats(15, BaseStat.str),
        2591133 to stats(15, BaseStat.dex),
        2591134 to stats(15, BaseStat.inte),
        2591135 to stats(15, BaseStat.luk),
        2591136 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591137 to stats(4, BaseStat.pad),
        2591138 to stats(4, BaseStat.mad),
        2591139 to stats(600, BaseStat.mhp),
        2591140 to stats(20, BaseStat.str),
        2591141 to stats(20, BaseStat.dex),
        2591142 to stats(20, BaseStat.inte),
        2591143 to stats(20, BaseStat.luk),
        2591144 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591145 to stats(5, BaseStat.pad),
        2591146 to stats(5, BaseStat.mad),
        2591147 to stats(800, BaseStat.mhp),
        2591148 to stats(3, BaseStat.str),
        2591149 to stats(3, BaseStat.dex),
        2591150 to stats(3, BaseStat.inte),
        2591151 to stats(3, BaseStat.luk),
        2591152 to stats(150, BaseStat.mhp),
        2591153 to stats(150, BaseStat.mmp),
        2591154 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591155 to stats(12, BaseStat.str),
        2591156 to stats(12, BaseStat.dex),
        2591157 to stats(12, BaseStat.inte),
        2591158 to stats(12, BaseStat.luk),
        2591159 to stats(8, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591160 to stats(3, BaseStat.pad),
        2591161 to stats(3, BaseStat.mad),
        2591162 to stats(500, BaseStat.mhp),
        2591164 to stats(3, BaseStat.str),
        2591165 to stats(3, BaseStat.dex),
        2591166 to stats(3, BaseStat.inte),
        2591167 to stats(3, BaseStat.luk),
        2591168 to stats(150, BaseStat.mhp),
        2591169 to stats(150, BaseStat.mmp),
        2591170 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591171 to stats(12, BaseStat.str),
        2591172 to stats(12, BaseStat.dex),
        2591173 to stats(12, BaseStat.inte),
        2591174 to stats(12, BaseStat.luk),
        2591175 to stats(8, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591176 to stats(3, BaseStat.pad),
        2591177 to stats(3, BaseStat.mad),
        2591178 to stats(500, BaseStat.mhp),
        2591179 to stats(24, BaseStat.str),
        2591180 to stats(24, BaseStat.dex),
        2591181 to stats(24, BaseStat.inte),
        2591182 to stats(24, BaseStat.luk),
        2591183 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591184 to stats(6, BaseStat.pad),
        2591185 to stats(6, BaseStat.mad),
        2591186 to stats(960, BaseStat.mhp),
        2591187 to stats(4, BaseStat.str),
        2591188 to stats(4, BaseStat.dex),
        2591189 to stats(4, BaseStat.inte),
        2591190 to stats(4, BaseStat.luk),
        2591191 to stats(180, BaseStat.mhp),
        2591192 to stats(180, BaseStat.mmp),
        2591193 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591194 to stats(18, BaseStat.str),
        2591195 to stats(18, BaseStat.dex),
        2591196 to stats(18, BaseStat.inte),
        2591197 to stats(18, BaseStat.luk),
        2591198 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591199 to stats(4, BaseStat.pad),
        2591200 to stats(4, BaseStat.mad),
        2591201 to stats(700, BaseStat.mhp),
        2591203 to stats(4, BaseStat.str),
        2591204 to stats(4, BaseStat.dex),
        2591205 to stats(4, BaseStat.inte),
        2591206 to stats(4, BaseStat.luk),
        2591207 to stats(180, BaseStat.mhp),
        2591208 to stats(180, BaseStat.mmp),
        2591209 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591210 to stats(18, BaseStat.str),
        2591211 to stats(18, BaseStat.dex),
        2591212 to stats(18, BaseStat.inte),
        2591213 to stats(18, BaseStat.luk),
        2591214 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591215 to stats(4, BaseStat.pad),
        2591216 to stats(4, BaseStat.mad),
        2591217 to stats(700, BaseStat.mhp),
        2591218 to stats(7, BaseStat.str),
        2591219 to stats(7, BaseStat.dex),
        2591220 to stats(7, BaseStat.inte),
        2591221 to stats(7, BaseStat.dex),
        2591222 to stats(300, BaseStat.mhp),
        2591223 to stats(300, BaseStat.mmp),
        2591224 to stats(5, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591225 to stats(15, BaseStat.str),
        2591226 to stats(15, BaseStat.dex),
        2591227 to stats(15, BaseStat.inte),
        2591228 to stats(15, BaseStat.luk),
        2591229 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591230 to stats(4, BaseStat.pad),
        2591231 to stats(4, BaseStat.mad),
        2591232 to stats(600, BaseStat.mhp),
        2591234 to stats(7, BaseStat.str),
        2591235 to stats(7, BaseStat.dex),
        2591236 to stats(7, BaseStat.inte),
        2591237 to stats(7, BaseStat.dex),
        2591238 to stats(300, BaseStat.mhp),
        2591239 to stats(300, BaseStat.mmp),
        2591240 to stats(5, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591241 to stats(15, BaseStat.str),
        2591242 to stats(15, BaseStat.dex),
        2591243 to stats(15, BaseStat.inte),
        2591244 to stats(15, BaseStat.luk),
        2591245 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591246 to stats(4, BaseStat.pad),
        2591247 to stats(4, BaseStat.mad),
        2591248 to stats(600, BaseStat.mhp),
        2591249 to stats(3, BaseStat.str),
        2591250 to stats(3, BaseStat.dex),
        2591251 to stats(3, BaseStat.inte),
        2591252 to stats(3, BaseStat.luk),
        2591253 to stats(150, BaseStat.mhp),
        2591254 to stats(150, BaseStat.mmp),
        2591255 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591256 to stats(24, BaseStat.str),
        2591257 to stats(24, BaseStat.dex),
        2591258 to stats(24, BaseStat.inte),
        2591259 to stats(24, BaseStat.luk),
        2591260 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591261 to stats(6, BaseStat.pad),
        2591262 to stats(6, BaseStat.mad),
        2591263 to stats(960, BaseStat.mhp),
        2591265 to stats(3, BaseStat.str),
        2591266 to stats(3, BaseStat.dex),
        2591267 to stats(3, BaseStat.inte),
        2591268 to stats(3, BaseStat.luk),
        2591269 to stats(150, BaseStat.mhp),
        2591270 to stats(150, BaseStat.mmp),
        2591271 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591272 to stats(24, BaseStat.str),
        2591273 to stats(24, BaseStat.dex),
        2591274 to stats(24, BaseStat.inte),
        2591275 to stats(24, BaseStat.luk),
        2591276 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591277 to stats(6, BaseStat.pad),
        2591278 to stats(6, BaseStat.mad),
        2591279 to stats(960, BaseStat.mhp),
        2591288 to stats(24, BaseStat.str),
        2591289 to stats(24, BaseStat.dex),
        2591290 to stats(24, BaseStat.inte),
        2591291 to stats(24, BaseStat.luk),
        2591292 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591293 to stats(6, BaseStat.pad),
        2591294 to stats(6, BaseStat.mad),
        2591295 to stats(960, BaseStat.mhp),
        2591297 to stats(20, BaseStat.str),
        2591298 to stats(18, BaseStat.dex),
        2591299 to stats(18, BaseStat.inte),
        2591300 to stats(18, BaseStat.luk),
        2591301 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591302 to stats(4, BaseStat.pad),
        2591303 to stats(4, BaseStat.mad),
        2591304 to stats(700, BaseStat.mhp),
        2591306 to stats(18, BaseStat.str),
        2591307 to stats(18, BaseStat.dex),
        2591308 to stats(20, BaseStat.inte),
        2591309 to stats(18, BaseStat.luk),
        2591310 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591311 to stats(4, BaseStat.pad),
        2591312 to stats(4, BaseStat.mad),
        2591313 to stats(700, BaseStat.mhp),
        2591315 to stats(18, BaseStat.str),
        2591316 to stats(18, BaseStat.dex),
        2591317 to stats(18, BaseStat.inte),
        2591318 to stats(20, BaseStat.luk),
        2591319 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591320 to stats(4, BaseStat.pad),
        2591321 to stats(4, BaseStat.mad),
        2591322 to stats(700, BaseStat.mhp),
        2591324 to stats(18, BaseStat.str),
        2591325 to stats(20, BaseStat.dex),
        2591326 to stats(18, BaseStat.inte),
        2591327 to stats(18, BaseStat.luk),
        2591328 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591329 to stats(4, BaseStat.pad),
        2591330 to stats(4, BaseStat.mad),
        2591331 to stats(700, BaseStat.mhp),
        2591333 to stats(18, BaseStat.str),
        2591334 to stats(18, BaseStat.dex),
        2591335 to stats(18, BaseStat.inte),
        2591336 to stats(18, BaseStat.luk),
        2591337 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591338 to stats(4, BaseStat.pad),
        2591339 to stats(4, BaseStat.mad),
        2591340 to stats(700, BaseStat.mhp),
        2591342 to stats(20, BaseStat.str),
        2591343 to stats(18, BaseStat.dex),
        2591344 to stats(18, BaseStat.inte),
        2591345 to stats(18, BaseStat.luk),
        2591346 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591347 to stats(4, BaseStat.pad),
        2591348 to stats(4, BaseStat.mad),
        2591349 to stats(700, BaseStat.mhp),
        2591350 to stats(18, BaseStat.str),
        2591351 to stats(18, BaseStat.dex),
        2591352 to stats(20, BaseStat.inte),
        2591353 to stats(18, BaseStat.luk),
        2591354 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591355 to stats(4, BaseStat.pad),
        2591356 to stats(4, BaseStat.mad),
        2591357 to stats(700, BaseStat.mhp),
        2591358 to stats(18, BaseStat.str),
        2591359 to stats(18, BaseStat.dex),
        2591360 to stats(18, BaseStat.inte),
        2591361 to stats(20, BaseStat.luk),
        2591362 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591363 to stats(4, BaseStat.pad),
        2591364 to stats(4, BaseStat.mad),
        2591365 to stats(700, BaseStat.mhp),
        2591366 to stats(18, BaseStat.str),
        2591367 to stats(20, BaseStat.dex),
        2591368 to stats(18, BaseStat.inte),
        2591369 to stats(18, BaseStat.luk),
        2591370 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591371 to stats(4, BaseStat.pad),
        2591372 to stats(4, BaseStat.mad),
        2591373 to stats(700, BaseStat.mhp),
        2591374 to stats(18, BaseStat.str),
        2591375 to stats(18, BaseStat.dex),
        2591376 to stats(18, BaseStat.inte),
        2591377 to stats(18, BaseStat.luk),
        2591378 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591379 to stats(4, BaseStat.pad),
        2591380 to stats(4, BaseStat.mad),
        2591381 to stats(700, BaseStat.mhp),
        2591383 to stats(20, BaseStat.str),
        2591384 to stats(20, BaseStat.dex),
        2591385 to stats(20, BaseStat.inte),
        2591386 to stats(20, BaseStat.luk),
        2591387 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591388 to stats(5, BaseStat.pad),
        2591389 to stats(5, BaseStat.mad),
        2591390 to stats(800, BaseStat.mhp),
        2591392 to stats(20, BaseStat.str),
        2591393 to stats(20, BaseStat.dex),
        2591394 to stats(20, BaseStat.inte),
        2591395 to stats(20, BaseStat.luk),
        2591396 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591397 to stats(5, BaseStat.pad),
        2591398 to stats(5, BaseStat.mad),
        2591399 to stats(800, BaseStat.mhp),
        2591401 to stats(24, BaseStat.str),
        2591402 to stats(24, BaseStat.dex),
        2591403 to stats(24, BaseStat.inte),
        2591404 to stats(24, BaseStat.luk),
        2591405 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591406 to stats(6, BaseStat.pad),
        2591407 to stats(6, BaseStat.mad),
        2591408 to stats(960, BaseStat.mhp),
        2591410 to stats(24, BaseStat.str),
        2591411 to stats(24, BaseStat.dex),
        2591412 to stats(24, BaseStat.inte),
        2591413 to stats(24, BaseStat.luk),
        2591414 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591415 to stats(6, BaseStat.pad),
        2591416 to stats(6, BaseStat.mad),
        2591417 to stats(960, BaseStat.mhp),
        2591419 to stats(24, BaseStat.str),
        2591420 to stats(24, BaseStat.dex),
        2591421 to stats(24, BaseStat.inte),
        2591422 to stats(24, BaseStat.luk),
        2591423 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591424 to stats(6, BaseStat.pad),
        2591425 to stats(6, BaseStat.mad),
        2591426 to stats(960, BaseStat.mhp),
        2591428 to stats(20, BaseStat.str),
        2591429 to stats(20, BaseStat.dex),
        2591430 to stats(20, BaseStat.inte),
        2591431 to stats(20, BaseStat.luk),
        2591432 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591433 to stats(5, BaseStat.pad),
        2591434 to stats(5, BaseStat.mad),
        2591435 to stats(800, BaseStat.mhp),
        2591436 to stats(20, BaseStat.str),
        2591437 to stats(20, BaseStat.dex),
        2591438 to stats(20, BaseStat.inte),
        2591439 to stats(20, BaseStat.luk),
        2591440 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591441 to stats(5, BaseStat.pad),
        2591442 to stats(5, BaseStat.mad),
        2591443 to stats(800, BaseStat.mhp),
        2591444 to stats(24, BaseStat.str),
        2591445 to stats(24, BaseStat.dex),
        2591446 to stats(24, BaseStat.inte),
        2591447 to stats(24, BaseStat.luk),
        2591448 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591449 to stats(6, BaseStat.pad),
        2591450 to stats(6, BaseStat.mad),
        2591451 to stats(960, BaseStat.mhp),
        2591452 to stats(24, BaseStat.str),
        2591453 to stats(24, BaseStat.dex),
        2591454 to stats(24, BaseStat.inte),
        2591455 to stats(24, BaseStat.luk),
        2591456 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591457 to stats(6, BaseStat.pad),
        2591458 to stats(6, BaseStat.mad),
        2591459 to stats(960, BaseStat.mhp),
        2591460 to stats(24, BaseStat.str),
        2591461 to stats(24, BaseStat.dex),
        2591462 to stats(24, BaseStat.inte),
        2591463 to stats(24, BaseStat.luk),
        2591464 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591465 to stats(6, BaseStat.pad),
        2591466 to stats(6, BaseStat.mad),
        2591467 to stats(960, BaseStat.mhp),
        2591468 to stats(12, BaseStat.str),
        2591469 to stats(12, BaseStat.dex),
        2591470 to stats(12, BaseStat.inte),
        2591471 to stats(12, BaseStat.luk),
        2591472 to stats(8, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591473 to stats(3, BaseStat.pad),
        2591474 to stats(3, BaseStat.mad),
        2591475 to stats(500, BaseStat.mhp),
        2591476 to stats(12, BaseStat.str),
        2591477 to stats(12, BaseStat.dex),
        2591478 to stats(12, BaseStat.inte),
        2591479 to stats(12, BaseStat.luk),
        2591480 to stats(8, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591481 to stats(3, BaseStat.pad),
        2591482 to stats(3, BaseStat.mad),
        2591483 to stats(500, BaseStat.mhp),
        2591487 to stats(10, BaseStat.str),
        2591488 to stats(10, BaseStat.dex),
        2591489 to stats(10, BaseStat.inte),
        2591490 to stats(10, BaseStat.luk),
        2591491 to stats(7, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591492 to stats(3, BaseStat.pad),
        2591493 to stats(3, BaseStat.mad),
        2591494 to stats(400, BaseStat.mhp),
        2591509 to stats(20, BaseStat.str),
        2591510 to stats(20, BaseStat.dex),
        2591511 to stats(20, BaseStat.inte),
        2591512 to stats(20, BaseStat.luk),
        2591513 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591514 to stats(5, BaseStat.pad),
        2591515 to stats(5, BaseStat.mad),
        2591516 to stats(800, BaseStat.mhp),
        2591518 to stats(20, BaseStat.str),
        2591519 to stats(20, BaseStat.dex),
        2591520 to stats(20, BaseStat.inte),
        2591521 to stats(20, BaseStat.luk),
        2591522 to stats(12, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591523 to stats(5, BaseStat.pad),
        2591524 to stats(5, BaseStat.mad),
        2591525 to stats(800, BaseStat.mhp),
        2591528 to stats(4, BaseStat.str),
        2591529 to stats(4, BaseStat.dex),
        2591530 to stats(4, BaseStat.inte),
        2591531 to stats(4, BaseStat.luk),
        2591532 to stats(180, BaseStat.mhp),
        2591533 to stats(180, BaseStat.mmp),
        2591534 to stats(2, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591544 to stats(10, BaseStat.str),
        2591545 to stats(10, BaseStat.dex),
        2591546 to stats(10, BaseStat.inte),
        2591547 to stats(10, BaseStat.luk),
        2591548 to stats(7, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591549 to stats(3, BaseStat.pad),
        2591550 to stats(3, BaseStat.mad),
        2591551 to stats(400, BaseStat.mhp),
        2591553 to stats(10, BaseStat.str),
        2591554 to stats(10, BaseStat.dex),
        2591555 to stats(10, BaseStat.inte),
        2591556 to stats(10, BaseStat.luk),
        2591557 to stats(7, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591558 to stats(3, BaseStat.pad),
        2591559 to stats(3, BaseStat.mad),
        2591560 to stats(400, BaseStat.mhp),
        2591562 to stats(6, BaseStat.pddR),
        2591563 to stats(3, BaseStat.strR, BaseStat.dexR, BaseStat.intR, BaseStat.lukR),
        2591564 to stats(24, BaseStat.str),
        2591565 to stats(24, BaseStat.dex),
        2591566 to stats(24, BaseStat.inte),
        2591567 to stats(24, BaseStat.luk),
        2591568 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591569 to stats(6, BaseStat.pad),
        2591570 to stats(6, BaseStat.mad),
        2591571 to stats(960, BaseStat.mhp),
        2591573 to stats(24, BaseStat.str),
        2591574 to stats(24, BaseStat.dex),
        2591575 to stats(24, BaseStat.inte),
        2591576 to stats(24, BaseStat.luk),
        2591577 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591578 to stats(6, BaseStat.pad),
        2591579 to stats(6, BaseStat.mad),
        2591580 to stats(960, BaseStat.mhp),
        2591582 to stats(24, BaseStat.str),
        2591583 to stats(24, BaseStat.dex),
        2591584 to stats(24, BaseStat.inte),
        2591585 to stats(24, BaseStat.luk),
        2591586 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591587 to stats(6, BaseStat.pad),
        2591588 to stats(6, BaseStat.mad),
        2591589 to stats(960, BaseStat.mhp),
        2591591 to stats(24, BaseStat.str),
        2591592 to stats(24, BaseStat.dex),
        2591593 to stats(24, BaseStat.inte),
        2591594 to stats(24, BaseStat.luk),
        2591595 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591596 to stats(6, BaseStat.pad),
        2591597 to stats(6, BaseStat.mad),
        2591598 to stats(960, BaseStat.mhp),
        2591602 to stats(15, BaseStat.str),
        2591603 to stats(15, BaseStat.dex),
        2591604 to stats(15, BaseStat.inte),
        2591605 to stats(15, BaseStat.luk),
        2591606 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591607 to stats(4, BaseStat.pad),
        2591608 to stats(4, BaseStat.mad),
        2591609 to stats(600, BaseStat.mhp),
        2591611 to stats(15, BaseStat.str),
        2591612 to stats(15, BaseStat.dex),
        2591613 to stats(15, BaseStat.inte),
        2591614 to stats(15, BaseStat.luk),
        2591615 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591616 to stats(4, BaseStat.pad),
        2591617 to stats(4, BaseStat.mad),
        2591618 to stats(600, BaseStat.mhp),
        2591620 to stats(15, BaseStat.str),
        2591621 to stats(15, BaseStat.dex),
        2591622 to stats(15, BaseStat.inte),
        2591623 to stats(15, BaseStat.luk),
        2591624 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591625 to stats(4, BaseStat.pad),
        2591626 to stats(4, BaseStat.mad),
        2591627 to stats(600, BaseStat.mhp),
        2591632 to stats(24, BaseStat.str),
        2591633 to stats(24, BaseStat.dex),
        2591634 to stats(24, BaseStat.inte),
        2591635 to stats(24, BaseStat.luk),
        2591636 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591637 to stats(6, BaseStat.pad),
        2591638 to stats(6, BaseStat.mad),
        2591639 to stats(960, BaseStat.mhp),
        2591641 to stats(24, BaseStat.str),
        2591642 to stats(24, BaseStat.dex),
        2591643 to stats(24, BaseStat.inte),
        2591644 to stats(24, BaseStat.luk),
        2591645 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591646 to stats(6, BaseStat.pad),
        2591647 to stats(6, BaseStat.mad),
        2591648 to stats(960, BaseStat.mhp),
        2591651 to stats(24, BaseStat.str),
        2591652 to stats(24, BaseStat.dex),
        2591653 to stats(24, BaseStat.inte),
        2591654 to stats(24, BaseStat.luk),
        2591655 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591656 to stats(6, BaseStat.pad),
        2591657 to stats(6, BaseStat.mad),
        2591658 to stats(960, BaseStat.mhp),
        2591660 to stats(24, BaseStat.str),
        2591661 to stats(24, BaseStat.dex),
        2591662 to stats(24, BaseStat.inte),
        2591663 to stats(24, BaseStat.luk),
        2591664 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591665 to stats(6, BaseStat.pad),
        2591666 to stats(6, BaseStat.mad),
        2591667 to stats(960, BaseStat.mhp),
        2591668 to stats(24, BaseStat.str),
        2591669 to stats(24, BaseStat.dex),
        2591670 to stats(24, BaseStat.inte),
        2591671 to stats(24, BaseStat.luk),
        2591672 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591673 to stats(6, BaseStat.pad),
        2591674 to stats(6, BaseStat.mad),
        2591675 to stats(960, BaseStat.mhp),
        2591677 to stats(24, BaseStat.str),
        2591678 to stats(24, BaseStat.dex),
        2591679 to stats(24, BaseStat.inte),
        2591680 to stats(24, BaseStat.luk),
        2591681 to stats(15, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591682 to stats(6, BaseStat.pad),
        2591683 to stats(6, BaseStat.mad),
        2591684 to stats(960, BaseStat.mhp),
        2591688 to stats(15, BaseStat.str),
        2591689 to stats(15, BaseStat.dex),
        2591690 to stats(15, BaseStat.inte),
        2591691 to stats(15, BaseStat.luk),
        2591692 to stats(10, BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk),
        2591693 to stats(4, BaseStat.pad),
        2591694 to stats(4, BaseStat.mad),
        2591695 to stats(600, BaseStat.mhp),
    )

    // ---------------------------------------------------------------------------------------- Magnificent souls

    /** Line codes (Item.wz ItemOption ids, so the client shows the right kind of line). */
    const val LINE_HP = 32005
    const val LINE_ALL_STAT = 32086
    const val LINE_ATT = 32011
    const val LINE_ATT_R = 32051
    const val LINE_MATT = 32012
    const val LINE_MATT_R = 32053
    const val LINE_CRIT = 32057
    const val LINE_IED = 32291
    const val LINE_BOSS = 32601

    private enum class Tier(
        val hp: Int,
        val allStat: Int,
        val att: Int,
        val crit: Int,
        val ied: Int,
        val boss: Int,
    ) {
        // HP, All Stat, ATT/MATT, Crit %, IED %, Boss %; SSS: All Stat and ATT/MATT are %
        B(1000, 10, 5, 5, 3, 3),
        B_PLUS(1100, 12, 6, 6, 3, 3),
        A(1200, 15, 7, 7, 4, 4),
        S(1300, 17, 8, 8, 4, 4),
        SS(1500, 20, 10, 10, 5, 5),
        SSS(2000, 5, 3, 12, 7, 7),
    }

    /** S tier souls with one stronger line. */
    private enum class Special {
        NONE, VICIOUS_HUNTER, BAD_BRAWLER, BLACK_KNIGHT, MAD_MAGE, RAMPANT_CYBORG
    }

    private class MagTier(
        val tier: Tier,
        val special: Special,
        /** The one line (a LINE_* code) this soul always gives, or 0 when it rolls one of seven. */
        val fixedKind: Int = 0,
    )

    /** Lucid and Verus Hilla repeats, Baldrix, First Adversary, Malefic Star, Jupiter. */
    private val SSS_ADDED = intArrayOf(2591735, 2591753, 2591779, 2591826, 2591859, 2591876)

    /** Magnus, Lotus, Damien, Lucid, Will, Verus Hilla, Darknell, Kai, Dragon Roar, Mayrin: 3% Attack Power only. */
    private val FIXED_ATT = intArrayOf(2591802, 2591804, 2591806, 2591808, 2591810, 2591812, 2591814, 2591849, 2591885, 2591887)

    /** The same ten bosses, 3% Magic ATT only. */
    private val FIXED_MATT = intArrayOf(2591803, 2591805, 2591807, 2591809, 2591811, 2591813, 2591815, 2591850, 2591886, 2591888)

    private val MAGNIFICENT_MUT: MutableMap<Int, MagTier> = HashMap()

    private val MAGNIFICENT: Map<Int, MagTier> = mapOf(
        2591202 to MagTier(Tier.S, Special.NONE),
        2591341 to MagTier(Tier.S, Special.BAD_BRAWLER),
        2591085 to MagTier(Tier.B, Special.NONE),
        2591305 to MagTier(Tier.S, Special.BLACK_KNIGHT),
        2591409 to MagTier(Tier.SSS, Special.NONE),
        2591088 to MagTier(Tier.SSS, Special.NONE),
        2591572 to MagTier(Tier.SSS, Special.NONE),
        2591581 to MagTier(Tier.SSS, Special.NONE),
        2591676 to MagTier(Tier.SSS, Special.NONE),
        2591697 to MagTier(Tier.SSS, Special.NONE),
        2591610 to MagTier(Tier.A, Special.NONE),
        2591696 to MagTier(Tier.A, Special.NONE),
        2591484 to MagTier(Tier.B_PLUS, Special.NONE),
        2591233 to MagTier(Tier.A, Special.NONE),
        2591427 to MagTier(Tier.SSS, Special.NONE),
        2591590 to MagTier(Tier.SSS, Special.NONE),
        2591314 to MagTier(Tier.S, Special.MAD_MAGE),
        2591264 to MagTier(Tier.SSS, Special.NONE),
        2591296 to MagTier(Tier.SSS, Special.NONE),
        2591561 to MagTier(Tier.B, Special.NONE),
        2591619 to MagTier(Tier.A, Special.NONE),
        2591391 to MagTier(Tier.SS, Special.NONE),
        2591087 to MagTier(Tier.SS, Special.NONE),
        2591486 to MagTier(Tier.SS, Special.NONE),
        2591323 to MagTier(Tier.S, Special.RAMPANT_CYBORG),
        2591485 to MagTier(Tier.B_PLUS, Special.NONE),
        2591552 to MagTier(Tier.B, Special.NONE),
        2591517 to MagTier(Tier.SS, Special.NONE),
        2591418 to MagTier(Tier.SSS, Special.NONE),
        2591659 to MagTier(Tier.SSS, Special.NONE),
        2591698 to MagTier(Tier.SSS, Special.NONE),
        2591332 to MagTier(Tier.S, Special.VICIOUS_HUNTER),
        2591400 to MagTier(Tier.SS, Special.NONE),
        2591086 to MagTier(Tier.A, Special.NONE),
        2591640 to MagTier(Tier.SSS, Special.NONE),
        2591163 to MagTier(Tier.B_PLUS, Special.NONE),
    )

    init {
        // Repeat souls of Lucid (2591735) and Verus Hilla (2591753): 4252.txt:34 lists them like the first ones, so the
        // same SSS lines. Then the new bosses (all SSS, seven lines: Attack Power 3%, Magic ATT 3%, All Stats 5%,
        // Max HP 2,000, Crit 12%, IED 7%, Boss 7%): Baldrix, First Adversary, Malefic Star, Jupiter.
        // Baldrix, 31006.txt:138-146: "Magnificent Baldrix Soul / Grants the following bonus stats at random: Weapon
        // Attack: +3 / Magic ATT: +3% / All Stats: +5% / Max HP: +2,000 / Critical Rate: +12% / Ignored Enemy
        // Defense: +7% / Boss Damage: +7%" (the "+3" without a % is the patch note's slip; the other six lines match SSS)
        // First Adversary, 33938.txt:562-572: "Magnificent First Adversary's Soul ... Grants the following bonus stats at
        // random: Attack Power: +3% / Magic ATT: +3% / All Stats: +5% / Max HP: +2,000 / Critical Rate: +12% /
        // Ignored Enemy Defense: +7% / Boss Damage: +7%"
        // Malefic Star, 41138.txt:719-721: "Magnificent Malefic Star Soul / Grants the following bonus stats at random:
        // Weapon Attack: +3% | Magic ATT: +3% | All Stats: +5% | Max HP: +2,000 | Critical Rate: +12% | Ignored Enemy
        // Defense: +7% | Boss Damage: +7%"
        // Jupiter, 42415.txt:120-122: "Magnificent Jupiter Soul / Grants the following bonus stats at random: Attack
        // Power: +3% | Magic ATT: +3% | All Stats: +5% | Max HP: +2,000 | Critical Rate: +12% | Ignored Enemy Defense:
        // +7% | Boss Damage: +7%"
        for (id in SSS_ADDED) {
        MAGNIFICENT_MUT[id] = MagTier(Tier.SSS, Special.NONE)
        }
        // Fixed-line souls: each one's own String.wz Consume desc says "Bonus Potential stats are set at 3% Attack
        // Power" or "3% Magic ATT" (also 41138.txt:882 for Kai, 47132.txt:3620-3621 for Mayrin). Option 306 = incPADr 3,
        // 307 = incMADr 3 (ItemOption.img), the SSS ATT and MATT lines.
        for (id in FIXED_ATT) {
        MAGNIFICENT_MUT[id] = MagTier(Tier.SSS, Special.NONE, LINE_ATT_R)
        }
        for (id in FIXED_MATT) {
        MAGNIFICENT_MUT[id] = MagTier(Tier.SSS, Special.NONE, LINE_MATT_R)
        }
    }

    private fun magnificent(soulItemId: Int): MagTier? = MAGNIFICENT[soulItemId] ?: MAGNIFICENT_MUT[soulItemId]

    @JvmStatic
    fun isMagnificentSoul(soulItemId: Int): Boolean = MAGNIFICENT.containsKey(soulItemId) || MAGNIFICENT_MUT.containsKey(soulItemId)

    /**
     * The soul option ids Item.wz ItemOption.img holds for Magnificent soul lines, per tier. The client draws the
     * line from this id, so it has to be the soul-specific one (the 32xxx potential options have other values).
     * Order: HP, All Stat, ATT, MATT, Crit, IED, Boss. Ids with the same value are interchangeable to the client.
     */
    private val LINE_OPTIONS: MutableMap<Tier, IntArray> = EnumMap(Tier::class.java)

    /** Every soul-specific line option id mapped to its line kind (the LINE_* code the stats switch uses). */
    private val OPTION_KIND: MutableMap<Int, Int> = HashMap()

    private fun lines(t: Tier, ids: String) {
        val o = ids.split(",").map { it.toInt() }.toIntArray()
        LINE_OPTIONS[t] = o
        val sss = t == Tier.SSS
        val kinds = intArrayOf(
            LINE_HP, LINE_ALL_STAT, if (sss) LINE_ATT_R else LINE_ATT, if (sss) LINE_MATT_R else LINE_MATT,
            LINE_CRIT, LINE_IED, LINE_BOSS
        )
        for (i in kinds.indices) {
            OPTION_KIND[o[i]] = kinds[i]
        }
    }

    /** The S tier specials' stronger line: the soul option with that value. */
    private val OPT_HP_1500 = 142
    private val OPT_ALL_STAT_20 = 209
    private val OPT_ATT_10 = 161
    private val OPT_MATT_10 = 162
    private val OPT_CRIT_10 = 303

    init {
        lines(Tier.B, "140,207,155,156,301,401,601")
        lines(Tier.B_PLUS, "176,206,171,172,304,401,601")
        lines(Tier.A, "141,208,159,160,302,402,602")
        lines(Tier.S, "190,212,191,192,308,402,602")
        lines(Tier.SS, "142,209,161,162,303,403,603")
        lines(Tier.SSS, "178,391,306,307,305,404,604")
    }

    /** @return the soul option id for one line kind (a LINE_* code) of a Magnificent soul */
    private fun lineOption(mt: MagTier, kind: Int): Int {
        val ids = LINE_OPTIONS.getValue(mt.tier)
        val e = mt.special
        return when (kind) {
            LINE_HP -> if (e == Special.VICIOUS_HUNTER) OPT_HP_1500 else ids[0]
            LINE_ALL_STAT -> if (e == Special.BAD_BRAWLER) OPT_ALL_STAT_20 else ids[1]
            LINE_ATT, LINE_ATT_R -> if (e == Special.BLACK_KNIGHT) OPT_ATT_10 else ids[2]
            LINE_MATT, LINE_MATT_R -> if (e == Special.MAD_MAGE) OPT_MATT_10 else ids[3]
            LINE_CRIT -> if (e == Special.RAMPANT_CYBORG) OPT_CRIT_10 else ids[4]
            LINE_IED -> ids[5]
            else -> ids[6]
        }
    }

    /**
     * @return a random line (the soul option id) for a Magnificent soul (one of seven, equal odds, or the one fixed line), or 0 if it isn't one
     */
    @JvmStatic
    fun getRandomMagnificentLine(soulItemId: Int): Int {
        val mt = magnificent(soulItemId) ?: return 0
        if (mt.fixedKind != 0) {
            return lineOption(mt, mt.fixedKind)
        }
        val kinds = listOf(LINE_HP, LINE_ALL_STAT, LINE_ATT, LINE_MATT, LINE_CRIT, LINE_IED, LINE_BOSS)
        return lineOption(mt, Util.getRandomFromCollection(kinds.toTypedArray())!!)
    }

    /**
     * @param soulItemId the soul item (2591xxx) on the weapon
     * @param line       the weapon's soul option (for Magnificent souls: the line chosen when it was applied)
     * @return the soul's stats, or null if this soul isn't known (then the Item.wz option is used)
     */
    @JvmStatic
    fun getSoulStats(soulItemId: Int, line: Int): Map<BaseStat, Double>? {
        val normal = NORMAL[soulItemId]
        if (normal != null) {
            return normal
        }
        val mt = magnificent(soulItemId) ?: return null
        val t = mt.tier
        val e = mt.special
        // soul option ids; the older 32xxx codes stay as they were
        val line0 = OPTION_KIND.getOrDefault(line, line)
        val res = EnumMap<BaseStat, Double>(BaseStat::class.java)
        when (line0) {
            LINE_HP -> res[BaseStat.mhp] = (if (e == Special.VICIOUS_HUNTER) 1500 else t.hp).toDouble()
            LINE_ALL_STAT -> {
                val `as` = if (e == Special.BAD_BRAWLER) 20 else t.allStat
                if (t == Tier.SSS) {
                    for (s in listOf(BaseStat.strR, BaseStat.dexR, BaseStat.intR, BaseStat.lukR)) {
                        res[s] = `as`.toDouble()
                    }
                } else {
                    for (s in listOf(BaseStat.str, BaseStat.dex, BaseStat.inte, BaseStat.luk)) {
                        res[s] = `as`.toDouble()
                    }
                }
            }

            LINE_ATT, LINE_ATT_R -> res[if (t == Tier.SSS) BaseStat.padR else BaseStat.pad] =
                (if (e == Special.BLACK_KNIGHT) 10 else t.att).toDouble()

            LINE_MATT, LINE_MATT_R -> res[if (t == Tier.SSS) BaseStat.madR else BaseStat.mad] =
                (if (e == Special.MAD_MAGE) 10 else t.att).toDouble()

            LINE_CRIT -> res[BaseStat.cr] = (if (e == Special.RAMPANT_CYBORG) 10 else t.crit).toDouble()
            LINE_IED -> res[BaseStat.ied] = t.ied.toDouble()
            LINE_BOSS -> res[BaseStat.bd] = t.boss.toDouble()
            else -> return null // a line from before this table (the Item.wz option is used)
        }
        return res as Map<BaseStat, Double>
    }

    // ------------------------------------------------------------------------------------------------- gauge

    /**
     * Soul gauge from one kill: 3-5 for a monster near the character's level, 1-3 for one far below it (official).
     */
    @JvmStatic
    fun getGaugeFromKill(charLevel: Int, mobLevel: Int): Int =
        // upper bound exclusive
        if (mobLevel >= charLevel - 20) Util.getRandom(3, 6) else Util.getRandom(1, 4)

    /**
     * ATT and Magic ATT a Soul Weapon gives by how full its gauge is (official): +10 to +20 with a soul applied,
     * +1 to +10 without one.
     */
    @JvmStatic
    fun getGaugeAttBonus(gauge: Int, hasSoul: Boolean): Int {
        if (gauge <= 0) {
            return 0
        }
        val step = minOf(5, (gauge - 1) / 100) // 1-100: 0, 101-200: 1, ... 501+: 5
        if (hasSoul) {
            return 10 + 2 * step
        }
        val empty = intArrayOf(1, 2, 4, 6, 8, 10)
        return empty[step]
    }

    // ------------------------------------------------------------------------------------------- soul drops

    /** Chance (out of 10000) that a boss clear (the last part or reward box of a boss fight) drops one of its souls. */
    const val BOSS_SOUL_CHANCE = 1500

    /** Chance (out of 10000) that a field boss with souls (Rex, Pianus, Mu Gong, ...) drops one. */
    const val AREA_BOSS_SOUL_CHANCE = 500

    /** Of the souls dropped, this many percent are Magnificent (when the boss has one). */
    const val MAGNIFICENT_SOUL_PERCENT = 10

    /** Mob names that don't contain their boss's name. */
    private val SOUL_NAME_ALIASES: Map<String, String> = mapOf("Final Music Box" to "Lucid", "Lost Light Mirror" to "Will")

    /** boss name -> {normal souls, Magnificent souls}, from the souls' names ("Beefy Zakum Soul" -> "Zakum") */
    @Volatile
    private var soulsByBoss: MutableMap<String, List<MutableList<Int>>>? = null

    private fun getSoulsByBoss(): MutableMap<String, List<MutableList<Int>>> {
        soulsByBoss?.let { return it }
        val res: MutableMap<String, List<MutableList<Int>>> = HashMap()
        val ids: MutableSet<Int> = TreeSet(NORMAL.keys)
        ids.addAll(MAGNIFICENT.keys)
        ids.addAll(MAGNIFICENT_MUT.keys)
        for (id in ids) {
            val name = StringData.getItemStringById(id)
            if (name == null || !name.endsWith(" Soul") || name.indexOf(' ') < 0) {
                continue
            }
            val boss = name.substring(name.indexOf(' ') + 1, name.length - " Soul".length).trim()
            if (boss.isEmpty()) {
                continue
            }
            val lists = res.getOrPut(boss) { listOf(ArrayList(), ArrayList()) }
            lists[if (isMagnificentSoul(id)) 1 else 0].add(id)
        }
        soulsByBoss = res
        return res
    }

    /** @return the souls' boss name this mob counts as (null: none), the longest one its name holds */
    private fun getSoulBoss(mobTemplateId: Int, exactName: Boolean): String? {
        var mobName = StringData.getMobStringById(mobTemplateId) ?: return null
        mobName = SOUL_NAME_ALIASES.getOrDefault(mobName, mobName)
        var best: String? = null
        for (boss in getSoulsByBoss().keys) {
            val match = if (exactName) {
                mobName.equals(boss, ignoreCase = true) || mobName.equals("Chaos $boss", ignoreCase = true)
            } else {
                mobName.contains(boss)
            }
            if (match && (best == null || boss.length > best.length)) {
                best = boss
            }
        }
        return best
    }

    /**
     * Rolls a soul drop for a dying mob: boss clears (`bossClear`) drop the souls of the boss their name holds,
     * other bosses only when their name is a soul's boss name (field bosses like Rex or Pianus; not boss parts such as
     * Zakum's arms).
     *
     * @param settings the settings of the world the mob dies in
     * @return the soul item to drop, or 0
     */
    @JvmStatic
    fun rollSoulDrop(mobTemplateId: Int, bossClear: Boolean, boss: Boolean, settings: FeatureValues): Int {
        if (!bossClear && !boss) {
            return 0
        }
        val chance = settings.getInt(
            if (bossClear) ServerFeatures.Feature.BOSS_SOUL_CHANCE
            else ServerFeatures.Feature.FIELD_BOSS_SOUL_CHANCE
        ) * 100
        if (chance <= 0 || !Util.succeedProp(chance, 10000)) {
            return 0
        }
        val name = getSoulBoss(mobTemplateId, !bossClear) ?: return 0
        val lists = getSoulsByBoss().getValue(name)
        var pool = if (lists[1].isNotEmpty() && Util.succeedProp(settings.getInt(ServerFeatures.Feature.MAGNIFICENT_SOUL_CHANCE))) {
            lists[1]
        } else {
            lists[0]
        }
        if (pool.isEmpty()) {
            pool = lists[1]
        }
        return if (pool.isEmpty()) 0 else Util.getRandomFromCollection(pool.toTypedArray())!!
    }
}
