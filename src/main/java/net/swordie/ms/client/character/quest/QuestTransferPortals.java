package net.swordie.ms.client.character.quest;

import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The portal a quest's transferField puts the player at: Quest.wz Act names it next to the field
 * (resources/data/quest-transfer-portals.tsv, made by tools/gen_quest_transfer_portals.py). Without a name, or when the
 * map has no such portal, the player arrives at the map's start portal.
 */
public final class QuestTransferPortals {
    private static final String START_PORTAL = "sp";

    private static final Supplier<Map<Long, String>> NAMES = DataTable.cached("quest-transfer-portals", t -> {
        Map<Long, String> map = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            map.put(key(r.i("quest"), r.i("step"), r.i("field")), r.str("portal"));
        }
        return Map.copyOf(map);
    });

    private QuestTransferPortals() {
    }

    public static final int START_STEP = 0;

    static long key(int questId, int step, int fieldId) {
        return ((long) questId * 2 + step) * 1_000_000_000L + fieldId;
    }

    static String name(int questId, int step, int fieldId) {
        return NAMES.get().get(key(questId, step, fieldId));
    }

    /**
     * @param step 0 = the quest's start, 1 = its completion
     * @return the portal of the field the quest's transferField names, else the field's start portal
     */
    public static Portal portal(Field field, int questId, int step) {
        String name = name(questId, step, field.getId());
        Portal portal = name == null ? null : field.getInfo().getPortalByName(name);
        return portal != null ? portal : field.getInfo().getPortalByName(START_PORTAL);
    }
}
