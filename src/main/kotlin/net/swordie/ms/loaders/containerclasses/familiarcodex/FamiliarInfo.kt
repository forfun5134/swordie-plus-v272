package net.swordie.ms.loaders.containerclasses.familiarcodex

import org.apache.logging.log4j.LogManager
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/** A familiar and the badges it counts towards. */
class FamiliarInfo {

    var familiarId: Int = 0

    var badgeSetIds: MutableSet<Int> = HashSet()

    fun write(dos: DataOutputStream) {
        try {
            dos.writeInt(familiarId)
            dos.writeByte(badgeSetIds.size)
            for (badgeSetId in badgeSetIds) {
                dos.writeByte(badgeSetId)
            }
        } catch (e: IOException) {
            log.error("FamiliarInfo.write", e)
        }
    }

    fun addBadgeSetId(badgeSetId: Int) {
        badgeSetIds.add(badgeSetId)
    }

    companion object {
        private val log = LogManager.getLogger(FamiliarInfo::class.java)

        /**
         * @return the familiar read, or null when the stream ended or broke mid-record
         *
         * The count is a byte, read signed as the original did: a count above 127 arrives negative and the loop is
         * skipped, exactly as before.
         */
        @JvmStatic
        fun read(dis: DataInputStream): FamiliarInfo? {
            var fi: FamiliarInfo? = null
            try {
                fi = FamiliarInfo()
                fi.familiarId = dis.readInt()
                val size = dis.readByte().toInt()
                for (i in 0 until size) {
                    fi.addBadgeSetId(dis.readByte().toInt())
                }
            } catch (e: IOException) {
                log.error("FamiliarInfo.read", e)
            }
            return fi
        }
    }
}
