package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.MapLoadable;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.MapTaggedObject;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The map object tags named after a quest that the server shows while that quest is in progress
 * (resources/data/quest-map-tags.tsv). Tags a quest names in QuestInfo/showLayerTag are left to the client.
 */
public final class QuestMapTags {

    private record Tag(String name, int quest) {
    }

    private static final Supplier<Map<Integer, List<Tag>>> TAGS = DataTable.cached("quest-map-tags", t -> t.rows().stream()
            .collect(Collectors.groupingBy(r -> r.i("field"),
                    Collectors.mapping(r -> new Tag(r.str("tag").trim(), r.i("quest")), Collectors.toList()))));

    private QuestMapTags() {
    }

    /** Every quest tag of the map, shown or hidden, one packet each as GMS sends them on entry. */
    public static void onEnter(Char chr) {
        for (Tag tag : TAGS.get().getOrDefault(chr.getFieldID(), List.of())) {
            chr.write(packet(chr, tag));
        }
    }

    /** The tags of the character's map that follow a quest that was just started, completed or dropped. */
    public static void onQuestChanged(Char chr, int questId) {
        for (Tag tag : TAGS.get().getOrDefault(chr.getFieldID(), List.of())) {
            if (tag.quest() == questId) {
                chr.write(packet(chr, tag));
            }
        }
    }

    private static OutPacket packet(Char chr, Tag tag) {
        return MapLoadable.setMapTaggedObjectSmoothVisible(
                new MapTaggedObject(tag.name(), chr.hasQuestInProgress(tag.quest()), 0, 0));
    }
}
