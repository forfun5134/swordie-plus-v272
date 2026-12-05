package net.swordie.ms.life.mob.boss.verushilla

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.mob.skill.MobSkillID

/** Verus Hilla's field objects: candles, Spirit Stones, the Soul Split hourglass and the Soul Altar. */
class VerusHillaFieldResult private constructor(private val type: VerusHillaFieldType) {

    private var arg1: Int = 0
    private var arg2: Int = 0
    private var arg3: Int = 0
    private var flag: Boolean = false
    private var stones: List<Boolean?>? = null
    private var counts: Map<Int, Int>? = null

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            VerusHillaFieldType.Candles -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeByte(false)
            }
            VerusHillaFieldType.LitCandles, VerusHillaFieldType.AltarTapsLeft -> outPacket.encodeInt(arg1)
            VerusHillaFieldType.SpiritStones -> {
                val s = stones!!
                outPacket.encodeInt(s.size)
                for (green in s) {
                    outPacket.encodeInt(0) // GMS sends 0
                    val state = if (green == null) SkullDeathCountType.Gone
                    else if (green) SkullDeathCountType.Green else SkullDeathCountType.Red
                    outPacket.encodeByte(state.getVal())
                }
            }
            VerusHillaFieldType.Hourglass -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(MobSkillID.TrueHillaScreenSwipe.getVal()) // Soul Split
                outPacket.encodeInt(SOUL_SPLIT_LEVEL)
            }
            VerusHillaFieldType.AltarCreate -> {
                outPacket.encodeInt(arg1)
                outPacket.encodeInt(arg2)
                outPacket.encodeInt(arg3)
            }
            VerusHillaFieldType.AltarRemove -> outPacket.encodeByte(flag)
            VerusHillaFieldType.DeathCounts -> {
                val c = counts!!
                outPacket.encodeInt(c.size)
                c.forEach { (chrId, count) ->
                    outPacket.encodeInt(chrId)
                    outPacket.encodeInt(count)
                }
            }
        }
    }

    companion object {
        /** Soul Split's level in the hourglass. */
        private const val SOUL_SPLIT_LEVEL: Int = 1

        /** How many candles there are. */
        @JvmStatic
        fun candles(total: Int): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.Candles).also { it.arg1 = total }

        /** How many candles are lit. */
        @JvmStatic
        fun litCandles(lit: Int): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.LitCandles).also { it.arg1 = lit }

        /** This player's Spirit Stones: true = green (usable), false = red (taken by a Red Thread), null = gone. */
        @JvmStatic
        fun spiritStones(stones: List<Boolean?>): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.SpiritStones).also { it.stones = stones }

        /** The Soul Split hourglass: time until it fills. */
        @JvmStatic
        fun hourglass(millis: Int): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.Hourglass).also { it.arg1 = millis }

        /** The Soul Altar appears, needing this many presses of the Interact key. */
        @JvmStatic
        fun altarCreate(x: Int, y: Int, taps: Int): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.AltarCreate).also {
                it.arg1 = x; it.arg2 = y; it.arg3 = taps
            }

        /** Presses still needed on the Soul Altar. */
        @JvmStatic
        fun altarTapsLeft(taps: Int): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.AltarTapsLeft).also { it.arg1 = taps }

        /** The Soul Altar goes (destroyed: the players broke it). */
        @JvmStatic
        fun altarRemove(destroyed: Boolean): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.AltarRemove).also { it.flag = destroyed }

        /** Every player's remaining Spirit Stones (character id, count). */
        @JvmStatic
        fun deathCounts(counts: Map<Int, Int>): VerusHillaFieldResult =
            VerusHillaFieldResult(VerusHillaFieldType.DeathCounts).also { it.counts = counts }
    }
}
