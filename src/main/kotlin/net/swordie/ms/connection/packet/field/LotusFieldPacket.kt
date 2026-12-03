package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Lotus fields (client 0x142808e30): LOTUS_ALERT_GAUGE, int type then its body. */
object LotusFieldPacket {

    enum class LotusGaugeType(private val v: Int) {
        Create(0),
        SetGauge(1),
        SetGauge2(2),
        SetMode(3),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun gauge(type: LotusGaugeType): OutPacket {
        val out = OutPacket(OutHeader.LOTUS_ALERT_GAUGE)
        out.encodeInt(type.getVal())
        return out
    }

    @JvmStatic
    fun create(difficulty: Int, phase: Int, alertMode: Int, gauge: Int, gauge2: Int): OutPacket {
        val out = gauge(LotusGaugeType.Create)
        out.encodeInt(difficulty)
        out.encodeInt(phase)
        out.encodeInt(alertMode)
        out.encodeInt(gauge)
        out.encodeInt(gauge2)
        return out
    }

    @JvmStatic
    fun setGauge(second: Boolean, value: Int, reason: Int, onPlayer: Boolean): OutPacket {
        val out = gauge(if (second) LotusGaugeType.SetGauge2 else LotusGaugeType.SetGauge)
        out.encodeInt(value)
        out.encodeInt(reason)
        out.encodeByte(onPlayer)
        return out
    }

    @JvmStatic
    fun setMode(mode: Int): OutPacket {
        val out = gauge(LotusGaugeType.SetMode)
        out.encodeInt(mode)
        return out
    }
}
