package net.swordie.ms.world.shop

import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.FileTime
import java.util.HashSet

/** A shop item's purchase limit: the kind of limit, and the dates it has already been bought on. */
class BuyLimitInfo {

    var type: Int = 0

    var dates: MutableSet<FileTime> = HashSet()

    fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(type)
        outPacket.encodeInt(0) // v265
        if (type == 1 || type == 3 || type == 4) {
            outPacket.encodeInt(dates.size)
            for (ft in dates) {
                outPacket.encodeFT(ft)
            }
            // both clients read one more time (0x140dd6410)
            outPacket.encodeFT(FileTime.fromType(FileTime.Type.ZERO_TIME))
        }
    }

    fun addDate(fileTime: FileTime) {
        dates.add(fileTime)
    }

    fun removeDate(fileTime: FileTime) {
        dates.remove(fileTime)
    }
}
