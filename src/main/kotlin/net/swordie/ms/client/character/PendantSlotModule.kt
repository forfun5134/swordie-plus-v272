package net.swordie.ms.client.character

import net.swordie.ms.client.character.quest.Quest
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.util.FileTime
import org.apache.logging.log4j.LogManager

/**
 * The second pendant slot is open for every character, for good. The client reads it from quest record 122700
 * (the slot's expiry as a FileTime); each login makes sure it holds the max time.
 */
object PendantSlotModule {

    private val log = LogManager.getLogger(PendantSlotModule::class.java)

    const val RECORD = 122700
    @JvmField
    val FOREVER: String = FileTime.MAX_TIME().toLong().toString()

    @JvmStatic
    fun onLogin(chr: Char) {
        try {
            val qm = chr.questManager
            var q = qm.getQuestById(RECORD)
            if (q == null || FOREVER != q.qrValue) {
                qm.setHiddenRecord(RECORD, FOREVER) // a plain record (122700 isn't a server-only id): sent at login
                q = qm.getQuestById(RECORD)
            }
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)))
        } catch (e: Exception) {
            log.error("Could not open the second pendant slot of " + chr.name, e)
        }
    }
}
