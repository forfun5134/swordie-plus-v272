package net.swordie.ms.life.drop

import net.swordie.ms.client.character.skills.Option

/** Item drop and meso rates one kill rolls with, in percent: 100 rolls every row at its table chance. */
@JvmRecord
data class KillRates(val drop: Int, val meso: Int) {

    companion object {
        @JvmField
        val BASE: Int = 100

        /** The most a killer's drop-rate stat and drop coupon add together, in percent (GMS: +500%). */
        @JvmField
        val DROP_BONUS_CAP: Int = 500

        @JvmStatic
        fun of(
            killerDropR: Int,
            killerMesoR: Int,
            dropCoupon: Int,
            serverDrop: Int,
            serverMeso: Int,
            deathDropFactor: Double,
            treasure: Option?,
            runeCurseRate: Double
        ): KillRates {
            var killerDrop = BASE + minOf(DROP_BONUS_CAP, killerDropR - BASE + (dropCoupon - 1) * BASE)
            killerDrop *= serverDrop
            killerDrop = (killerDrop * deathDropFactor).toInt()
            val killerMeso = killerMesoR * serverMeso
            val mobDrop = if (treasure != null) treasure.yOption else 0
            val mobMeso = if (treasure != null) treasure.zOption else 0
            return KillRates(
                ((mobDrop + killerDrop) * runeCurseRate / BASE).toInt(),
                ((mobMeso + killerMeso) * runeCurseRate / BASE).toInt()
            )
        }
    }
}
