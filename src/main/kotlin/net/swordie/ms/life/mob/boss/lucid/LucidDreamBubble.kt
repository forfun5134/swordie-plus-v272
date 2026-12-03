package net.swordie.ms.life.mob.boss.lucid

import net.swordie.ms.util.Position
import net.swordie.ms.util.Rect
import java.util.Random

/**
 * Lucid's Dream Bubbles, sent with her bomb as DO_LUCID_SKILL 238 level 12 (GMS 271): two in phase 1 and three in
 * phase 2, each a strip (left, top, right, bottom) with the bubble's x somewhere in it. The strips here are the ones
 * those ten casts use.
 */
object LucidDreamBubble {

    /** A horizontal strip a bubble can land on. */
    @JvmRecord
    data class Strip(val left: Int, val top: Int, val right: Int, val bottom: Int)

    @JvmRecord
    data class Bubble(val strip: Strip, val x: Int) {
        fun position(): Position = Position(x, strip.top)
    }

    /** MobSkill 238 level 12 special lt/rb: the bubble's box around its spot. */
    @JvmField
    val AREA: Rect = Rect(-150, -210, 150, 70)

    /**
     * MobSkill 238 level 12 special lt2/rb2: the bomb's box. Another player shares the blast when the box around them
     * meets the box around the carrier (v272 client 0x1436367e0, which then reports the sharers on In 1588).
     */
    @JvmField
    val BOMB_AREA: Rect = Rect(-150, -125, 150, 75)

    /** The blast deals this share of the carrier's max HP in all (maplestorywiki.net). */
    const val BLAST_MAX_HP_RATE: Double = 1.8

    /**
     * A carrier alone in a bubble takes half: GMS 271 takes 77904 HP to 7791 after the client reported a bubble (2),
     * and the blast kills after it reported none (1).
     */
    const val BUBBLE_MAX_HP_RATE: Double = 0.9

    // phase 1: the middle strip every cast, then the left or the right end
    internal val P1_MIDDLE = Strip(750, 44, 1290, 45)
    internal val P1_ENDS = listOf(Strip(75, 44, 270, 45), Strip(1620, 44, 1930, 45))

    // phase 2: the top and low strips every cast, one of three in between
    internal val P2_TOP = Strip(940, -850, 1090, -849)
    internal val P2_RIGHT = Strip(1025, -150, 1270, -149)
    internal val P2_LEFT = Strip(0, -275, 248, -274)
    internal val P2_HIGH_LEFT = Strip(150, -864, 500, -863)
    internal val P2_MIDDLE = listOf(P2_RIGHT, P2_LEFT, P2_HIGH_LEFT)
    internal val P2_LOW = Strip(535, -60, 685, -59)

    @JvmStatic
    fun pick(phase1: Boolean, random: Random): List<Bubble> {
        val bubbles = ArrayList<Bubble>()
        if (phase1) {
            bubbles.add(at(P1_MIDDLE, random))
            bubbles.add(at(P1_ENDS[random.nextInt(P1_ENDS.size)], random))
        } else {
            bubbles.add(at(P2_TOP, random))
            bubbles.add(at(P2_MIDDLE[random.nextInt(P2_MIDDLE.size)], random))
            bubbles.add(at(P2_LOW, random))
        }
        return bubbles
    }

    private fun at(strip: Strip, random: Random): Bubble =
        Bubble(strip, strip.left + random.nextInt(strip.right - strip.left + 1))

    @JvmStatic
    fun inAny(bubbles: List<Bubble>, pos: Position?): Boolean {
        if (pos == null) {
            return false
        }
        for (bubble in bubbles) {
            if (bubble.position().getRectAround(AREA).hasPositionInside(pos)) {
                return true
            }
        }
        return false
    }

    @JvmStatic
    fun sharesBlast(carrier: Position?, other: Position?): Boolean {
        if (carrier == null || other == null) {
            return false
        }
        val a = carrier.getRectAround(BOMB_AREA)
        val b = other.getRectAround(BOMB_AREA)
        return Math.max(a.left, b.left) < Math.min(a.right, b.right) &&
            Math.max(a.top, b.top) < Math.min(a.bottom, b.bottom)
    }

    /** The blast's total, as a share of the carrier's max HP, split between everyone it hits. */
    @JvmStatic
    fun blastMaxHpRate(carrierInBubble: Boolean, playersHit: Int): Double =
        if (carrierInBubble && playersHit <= 1) BUBBLE_MAX_HP_RATE else BLAST_MAX_HP_RATE
}
