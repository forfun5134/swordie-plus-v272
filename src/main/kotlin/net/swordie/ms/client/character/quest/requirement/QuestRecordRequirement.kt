package net.swordie.ms.client.character.quest.requirement

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.quest.Quest
import net.swordie.ms.loaders.DatSerializable
import java.io.IOException
import java.io.RandomAccessFile

/**
 * Quest record ("infoex") requirement, as found in Quest.wz/Check.img/[id]/[0|1]/infoex.
 *
 * Each entry compares a value from the quest record of quest [questID] (or of the quest itself when
 * there is no infoNumber):
 *
 *  * without `exVariable`, the whole record value is compared
 *  * with `exVariable`, the record is parsed as `key=value;...` and that key is compared
 *
 * `cond` selects the comparison: 0 (or absent) = equal, 1 = greater than or equal, 2 = less than or equal.
 * Entries are OR'ed together unless `QuestRecordAndOption` is set, in which case all must match.
 */
class QuestRecordRequirement : QuestStartRequirement {

    private var questID: Int = 0 // the quest whose record should be checked
    private var andOption: Boolean = false
    private var entries: MutableList<Entry> = ArrayList()

    constructor()

    constructor(questID: Int, andOption: Boolean) {
        this.questID = questID
        this.andOption = andOption
    }

    fun getQuestID(): Int = questID

    fun isAndOption(): Boolean = andOption

    fun getEntries(): MutableList<Entry> = entries

    fun addEntry(value: String?, cond: Int, exVariable: String?) {
        getEntries().add(Entry(value, cond, exVariable))
    }

    override fun hasRequirements(chr: Char): Boolean {
        if (getEntries().isEmpty()) {
            return true
        }
        val quest = chr.getQuestManager().getQuestById(getQuestID())
        return if (isAndOption()) {
            getEntries().all { it.matches(quest) }
        } else getEntries().any { it.matches(quest) }
    }

    @Throws(IOException::class)
    override fun write(dos: RandomAccessFile) {
        dos.writeInt(getQuestID())
        dos.writeBoolean(isAndOption())
        dos.writeShort(getEntries().size)
        for (e in getEntries()) {
            dos.writeUTF(e.getValue())
            dos.writeByte(e.getCond())
            dos.writeUTF(e.getExVariable())
        }
    }

    @Throws(IOException::class)
    override fun load(dis: RandomAccessFile): DatSerializable {
        val qrr = QuestRecordRequirement(dis.readInt(), dis.readBoolean())
        val size = dis.readShort().toInt()
        for (i in 0 until size) {
            qrr.addEntry(dis.readUTF(), dis.readByte().toInt(), dis.readUTF())
        }
        return qrr
    }

    class Entry(value: String?, cond: Int, exVariable: String?) {

        private val value: String = value ?: ""
        private val cond: Int = cond
        private val exVariable: String = exVariable ?: ""

        fun getValue(): String = value

        fun getCond(): Int = cond

        fun getExVariable(): String = exVariable

        /**
         * Gets the current value this entry refers to. A missing quest or key counts as an empty string.
         */
        private fun getCurrentValue(quest: Quest?): String {
            if (quest == null) {
                return ""
            }
            if (getExVariable().isEmpty()) {
                val qr = quest.getQRValue()
                return qr ?: ""
            }
            // parse without touching the quest's stored record (Quest#getProperty rewrites it)
            var v = findKey(quest.getQRValue(), getExVariable())
            if (v == null) {
                v = findKey(quest.getQRExValue(), getExVariable())
            }
            return v ?: ""
        }

        fun matches(quest: Quest?): Boolean {
            val current = getCurrentValue(quest)
            return when (getCond()) {
                COND_GREATER_OR_EQUAL -> compareNumeric(current, getValue()) >= 0
                COND_LESS_OR_EQUAL -> compareNumeric(current, getValue()) <= 0
                else -> {
                    if (current == getValue()) {
                        true
                    } else {
                        // "0" and an empty/missing record are equivalent for numeric comparisons
                        isNumber(getValue()) && isNumber(if (current.isEmpty()) "0" else current) &&
                            compareNumeric(current, getValue()) == 0
                    }
                }
            }
        }
    }

    companion object {
        const val COND_EQUAL: Int = 0
        const val COND_GREATER_OR_EQUAL: Int = 1
        const val COND_LESS_OR_EQUAL: Int = 2

        private fun findKey(record: String?, key: String): String? {
            if (record == null || record.isEmpty()) {
                return null
            }
            for (prop in record.split(";")) {
                val idx = prop.indexOf('=')
                if (idx > 0 && prop.substring(0, idx) == key) {
                    return prop.substring(idx + 1)
                }
            }
            return null
        }

        private fun isNumber(s: String?): Boolean {
            if (s == null || s.isEmpty()) {
                return false
            }
            return try {
                s.trim().toLong()
                true
            } catch (e: NumberFormatException) {
                false
            }
        }

        private fun compareNumeric(current: String, required: String): Int {
            val cur = if (isNumber(current)) current.trim().toLong() else 0L
            val req = if (isNumber(required)) required.trim().toLong() else 0L
            return cur.compareTo(req)
        }
    }
}
