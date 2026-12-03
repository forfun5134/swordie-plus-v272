package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Black Mage fields: BLACK_MAGE_FIELD_TIMER (int type then its body) and the falling obstacles of FieldSkill 100010. */
object BlackMageFieldPacket {

    /**
    * One obstacle of a BMObstacle burst: it moves from start to end (length = the distance) at speed, hits for damR %
    * of max HP within range; delay is when it starts. Fields as GMS sends them (Black Mage phases 1 and 2).
    */
    @JvmRecord
    data class Atom(
    val createType: Int,
    val type: Int,
    val key: Int,
    val sx: Int,
    val sy: Int,
    val ex: Int,
    val ey: Int,
    val range: Int,
    val damR: Int,
    val delay: Int,
    val height: Int,
    val speed: Int,
    val maxP: Int,
    val length: Int,
    val angle: Double,
    )

    enum class BlackMageTimerType(private val v: Int) {
        PhaseOver(1),
        NextPattern(2),
        Pattern(3),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun timer(type: BlackMageTimerType): OutPacket {
        val out = OutPacket(OutHeader.BLACK_MAGE_FIELD_TIMER)
        out.encodeInt(type.getVal())
        return out
    }

    @JvmStatic
    fun nextPattern(ms: Int): OutPacket {
        val out = timer(BlackMageTimerType.NextPattern)
        out.encodeInt(ms)
        return out
    }

    @JvmStatic
    fun clearObstacles(createType: Int): OutPacket {
        val out = OutPacket(OutHeader.OBSTACLE_CLEAR_BY_TYPE)
        out.encodeInt(createType)
        return out
    }

    @JvmStatic
    fun obstacle(a: Atom): OutPacket {
        val out = OutPacket(OutHeader.BLACK_MAGE_OBSTACLE)
        out.encodeByte(a.createType)
        out.encodeByte(true)
        out.encodeInt(a.type)
        out.encodeInt(a.key)
        out.encodeInt(a.sx)
        out.encodeInt(a.sy)
        out.encodeInt(a.ex)
        out.encodeInt(a.ey)
        out.encodeInt(a.range)
        out.encodeByte(false)// unknown flag, GMS sends 0
        out.encodeArr(ByteArray(16))// hit rect (GMS: empty)
        out.encodeInt(a.damR)
        out.encodeInt(0)// mob damR
        out.encodeInt(a.delay)
        out.encodeInt(a.height)
        out.encodeInt(a.speed)
        out.encodeInt(a.maxP)
        out.encodeInt(a.length)
        out.encodeDouble(a.angle)
        out.encodeInt(0); // unknown, GMS sends 0
        out.encodeInt(0); // unknown, GMS sends 0
        out.encodeByte(false)// unknown flag, GMS sends 0
        return out
    }
}
