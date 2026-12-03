package net.swordie.ms.loaders.containerclasses.familiarcodex

import org.apache.logging.log4j.LogManager
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException

/** One familiar badge: the familiars it holds, in order, and the options it grants. */
class BadgeInfo {

    var badgeId: Int = 0

    var name: String? = null

    /** familiar list (in order) */
    var famList: MutableList<Int> = ArrayList()

    var options: MutableList<Int> = ArrayList()

    fun addFamiliar(familiarId: Int) {
        famList.add(familiarId)
    }

    fun addOption(option: Int) {
        options.add(option)
    }

    fun write(dos: DataOutputStream) {
        try {
            dos.writeInt(badgeId)
            dos.writeUTF(name!!)
            dos.writeShort(famList.size)
            for (familiarId in famList) {
                dos.writeInt(familiarId)
            }
            dos.writeShort(options.size)
            for (option in options) {
                dos.writeInt(option)
            }
        } catch (e: IOException) {
            log.error("BadgeInfo.write", e)
        }
    }

    fun getPositionOfFamiliar(familiarId: Int): Int = famList.indexOf(familiarId)

    companion object {
        private val log = LogManager.getLogger(BadgeInfo::class.java)

        /** @return the badge read, or null when the stream ended or broke mid-record */
        @JvmStatic
        fun read(dis: DataInputStream): BadgeInfo? {
            var bi: BadgeInfo? = null
            try {
                bi = BadgeInfo()
                bi.badgeId = dis.readInt()
                bi.name = dis.readUTF()
                var size = dis.readShort().toInt()
                for (i in 0 until size) {
                    bi.addFamiliar(dis.readInt())
                }
                size = dis.readShort().toInt()
                for (i in 0 until size) {
                    bi.addOption(dis.readInt())
                }
            } catch (e: IOException) {
                log.error("BadgeInfo.read", e)
            }
            return bi
        }
    }
}
