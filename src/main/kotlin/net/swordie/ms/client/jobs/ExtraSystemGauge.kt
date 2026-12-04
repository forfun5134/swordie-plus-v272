package net.swordie.ms.client.jobs

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.WvsContext

/** The client's three gauge slots (EXTRA_SYSTEM_RESULT type 49): Mo Xuan's arts fill them, and every class gets them cleared on each field entry. */
object ExtraSystemGauge {

    @JvmField
    val DURATION_MS: Int = 3000

    internal const val SLOT_COUNT: Int = 3

    @JvmRecord
    data class Message(val slot: Int, val value: Int, val durationMs: Int, val on: Boolean)

    /** Every slot cleared; the duration counts from the last gauge change. */
    @JvmStatic
    fun clearAll(sinceChangeMs: Int): List<Message> {
        val messages = ArrayList<Message>()
        for (slot in 0 until SLOT_COUNT) {
            messages.add(Message(slot, 0, DURATION_MS - sinceChangeMs, false))
        }
        return messages
    }

    @JvmStatic
    fun write(chr: Char, message: Message) {
        chr.write(
            WvsContext.extraSystemGauge(
                message.slot, message.value, message.durationMs, message.on, chr.nextExtraSystemSeq()
            )
        )
    }

    /** Every slot cleared and then type 48: GMS sends them on each field entry, the login included. */
    @JvmStatic
    fun sendCleared(chr: Char) {
        clearAll(chr.getMsSinceGaugeChange()).forEach { write(chr, it) }
        chr.write(WvsContext.extraSystemGaugesCleared())
    }
}
