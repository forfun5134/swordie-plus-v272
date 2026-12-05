package net.swordie.ms.client.character.quest

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.packet.MapLoadable
import net.swordie.ms.loaders.DataTable
import net.swordie.ms.world.field.MapTaggedObject
import java.util.function.Supplier
import java.util.stream.Collectors

/**
 * The map object tags named after a quest that the server shows while that quest is in progress
 * (resources/data/quest-map-tags.tsv). Tags a quest names in QuestInfo/showLayerTag are left to the client.
 */
object QuestMapTags {

    private data class Tag(val name: String, val quest: Int)

    private val TAGS: Supplier<Map<Int, List<Tag>>> = DataTable.cached("quest-map-tags") { t ->
        t.rows().stream()
            .collect(
                Collectors.groupingBy(
                    { r -> r.i("field") },
                    Collectors.mapping({ r -> Tag(r.str("tag").trim(), r.i("quest")) }, Collectors.toList())
                )
            )
    }

    /** Every quest tag of the map, shown or hidden, one packet each as GMS sends them on entry. */
    @JvmStatic
    fun onEnter(chr: Char) {
        for (tag in TAGS.get().getOrDefault(chr.getFieldID(), listOf())) {
            chr.write(packet(chr, tag))
        }
    }

    /** The tags of the character's map that follow a quest that was just started, completed or dropped. */
    @JvmStatic
    fun onQuestChanged(chr: Char, questId: Int) {
        for (tag in TAGS.get().getOrDefault(chr.getFieldID(), listOf())) {
            if (tag.quest == questId) {
                chr.write(packet(chr, tag))
            }
        }
    }

    private fun packet(chr: Char, tag: Tag): OutPacket =
        MapLoadable.setMapTaggedObjectSmoothVisible(
            MapTaggedObject(tag.name, chr.hasQuestInProgress(tag.quest), 0, 0)
        )
}
