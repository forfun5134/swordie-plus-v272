package net.swordie.ms.client.character.quest

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.connection.packet.model.MessagePacket
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.world.field.Field
import java.util.function.Supplier

/** Visit and attack observations for the four Star Force introductions in v232 Quest.wz. */
object StarForceQuestModule {

    private val FIELD_QUEST: Supplier<Map<Int, Int>> = DataTable.cached("star-force-intro-fields") { t ->
        val m = HashMap<Int, Int>()
        t.rows().forEach { r -> r.ints("fields").forEach { f -> m[f] = r.i("quest") } }
        m
    }

    private fun questForField(fieldId: Int): Int = FIELD_QUEST.get().getOrDefault(fieldId, 0)

    @JvmStatic
    fun onEnter(chr: Char?, field: Field?) {
        if (chr == null || field == null) {
            return
        }
        val questId = questForField(field.getId())
        if (questId == 0 || !chr.getQuestManager().hasQuestInProgress(questId)) {
            return
        }
        val quest: Quest = chr.getQuestManager().getQuestById(questId)!!
        if (quest.getQRValue() != "1") {
            quest.setQrValue("1")
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)))
        }
    }

    /** Called only for a validated attack on a living monster, not merely entering its map. */
    @JvmStatic
    fun onAttack(chr: Char) {
        val questId = questForField(chr.getFieldID())
        if (questId == 0 || !chr.getQuestManager().hasQuestInProgress(questId)) {
            return
        }
        onEnter(chr, chr.getField()) // also handles accepting the quest while already in the field
        setAttackFlag(chr, chr.getQuestManager().getQuestById(questId)!!)
        setAttackFlag(chr, chr.getQuestManager().getOrCreateQuestById(25973))
        // "Star Power" (25972) offers itself on the first fight under Star Force and only explains it; these quests'
        // turn-in needs it done, and nothing else completes it
        if (!chr.getQuestManager().hasQuestCompleted(25972)) {
            chr.getScriptManager().completeQuestNoRewards(25972)
        }
    }

    private fun setAttackFlag(chr: Char, quest: Quest) {
        if (quest.getPropertyEx("1") != "1") {
            // The visit uses the WHOLE normal QR. Keep its independent attack flag in QREx.
            quest.setPropertyEx("1", "1")
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)))
        }
    }
}
