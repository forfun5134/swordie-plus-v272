package net.swordie.ms.constants

import net.swordie.ms.enums.EquipBaseStat
import net.swordie.ms.util.Util

/**
 * The change a successful Chaos Scroll makes to one stat, with GMS's odds in hundredths of a percent. The Incredible
 * scrolls (incRandVol) swap the largest change for 6, and Max HP and Max MP move ten times as much.
 */
object ChaosScrollRolls {

    private val CHAOS = intArrayOf(-5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 5)
    private val INCREDIBLE_CHAOS = intArrayOf(-6, -4, -3, -2, -1, 0, 1, 2, 3, 4, 6)
    private val CHAOS_ODDS = intArrayOf(494, 297, 365, 800, 1370, 1838, 1931, 1587, 1021, 198, 99)
    private val GOODNESS = intArrayOf(0, 1, 2, 3, 4, 5)
    private val INCREDIBLE_GOODNESS = intArrayOf(0, 1, 2, 3, 4, 6)
    private val GOODNESS_ODDS = intArrayOf(1838, 3301, 2387, 1387, 494, 593)
    private const val ODDS_TOTAL = 10_000
    private const val HP_MP_SCALE = 10

    @JvmStatic
    fun roll(stat: EquipBaseStat, incredible: Boolean, noNegative: Boolean): Int =
        change(stat, incredible, noNegative, Util.getRandom(ODDS_TOTAL - 1))

    @JvmStatic
    fun change(stat: EquipBaseStat, incredible: Boolean, noNegative: Boolean, ticketIn: Int): Int {
        val values = if (noNegative) {
            if (incredible) INCREDIBLE_GOODNESS else GOODNESS
        } else {
            if (incredible) INCREDIBLE_CHAOS else CHAOS
        }
        val odds = if (noNegative) GOODNESS_ODDS else CHAOS_ODDS
        val scale = if (stat == EquipBaseStat.iMaxHP || stat == EquipBaseStat.iMaxMP) HP_MP_SCALE else 1
        var ticket = ticketIn
        for (i in odds.indices) {
            ticket -= odds[i]
            if (ticket < 0) {
                return values[i] * scale
            }
        }
        return values[values.size - 1] * scale
    }
}
