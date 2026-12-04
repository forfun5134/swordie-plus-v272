package net.swordie.ms.connection.packet.field.kaling

import net.swordie.ms.connection.OutPacket

/** Kaling's gauges: the party's Willpower and the Spring, Summer and Fall gauges (perilsGauge keys 0-2). */
class KalingResult private constructor(private val type: KalingResultType) {

    private var willpower: Int = 0
    private var seasons: IntArray? = null
    private var flags: BooleanArray? = null

    companion object {
        const val SEASONS: Int = 3

        @JvmStatic
        fun willpower(willpower: Int): KalingResult {
            val r = KalingResult(KalingResultType.Willpower)
            r.willpower = willpower
            return r
        }

        @JvmStatic
        fun seasons(seasons: IntArray, flags: BooleanArray): KalingResult {
            val r = KalingResult(KalingResultType.Seasons)
            r.seasons = seasons
            r.flags = flags
            return r
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            KalingResultType.Willpower -> outPacket.encodeInt(willpower)
            KalingResultType.Seasons -> {
                for (i in 0 until SEASONS) {
                    outPacket.encodeInt(seasons!![i])
                    outPacket.encodeByte(flags!![i])
                }
            }
        }
    }
}
