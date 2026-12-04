package net.swordie.ms.connection.packet.field.kaling

import net.swordie.ms.connection.OutPacket

/** Qiongqi's map. */
class QiongqiResult private constructor(private val type: QiongqiResultType) {

    private var ms: Int = 0

    /** Ms until the next disturbance (Torn Spring); the tooltip says "under way" at 0. */
    companion object {
        @JvmStatic
        fun disturbanceTimer(ms: Int): QiongqiResult {
            val r = QiongqiResult(QiongqiResultType.DisturbanceTimer)
            r.ms = ms
            return r
        }
    }

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(type.getVal())
        when (type) {
            QiongqiResultType.DisturbanceTimer -> outPacket.encodeInt(ms)
        }
    }
}
