package net.swordie.ms.connection.packet.field

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.handlers.header.OutHeader

/** Hungry Muto fields: HUNGRY_MUTO_INFO, int type then its body. */
object HungryMutoFieldPacket {

    enum class HungryMutoType(private val v: Int) {
        Timer(1),
        Clear(2),
        NewOrder(3),
        OrderProgress(4),
        Carried(5),
        ;

        fun getVal(): Int = v
    }

    @JvmStatic
    fun info(type: HungryMutoType): OutPacket {
        val out = OutPacket(OutHeader.HUNGRY_MUTO_INFO)
        out.encodeInt(type.getVal())
        return out
    }

    @JvmStatic
    fun timer(ms: Int): OutPacket {
        val out = info(HungryMutoType.Timer)
        out.encodeInt(ms)
        return out
    }

    @JvmStatic
    fun clear(): OutPacket {
        return info(HungryMutoType.Clear)
    }

    @JvmStatic
    fun order(isNew: Boolean, dish: Int, food: Int, phase: Int, orderMs: Int, unknown: Int, order: Array<IntArray>): OutPacket {
        val out = info(if (isNew) HungryMutoType.NewOrder else HungryMutoType.OrderProgress)
        out.encodeInt(dish)
        out.encodeInt(food)
        out.encodeInt(phase)
        if (isNew) {
            out.encodeInt(orderMs)
            out.encodeInt(unknown)
        }
        out.encodeInt(order.size)
        for (line in order) {
            out.encodeInt(line[0])
            out.encodeInt(line[1])
            out.encodeInt(line[2])
        }
        return out
    }

    @JvmStatic
    fun carried(charId: Int, itemId: Int, count: Int): OutPacket {
        val out = info(HungryMutoType.Carried)
        out.encodeInt(1)
        out.encodeInt(charId)
        out.encodeInt(itemId)
        out.encodeInt(count)
        return out
    }
}
