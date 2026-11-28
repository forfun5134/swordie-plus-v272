package net.swordie.ms.client.character;

import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.loaders.EtcData;

import java.util.List;
import java.util.Map;

/**
 * The towns pinned to the Maple Guide's Fast Travel bar.
 * <p>
 * Save sends USER_GROWTH_HELPER_REQUEST {@code 03, int count, int row...} with the ContentsGuide.img/field rows
 * (client 0x1432f4d70). The client reads the bar back from quest-ex 101079, one key per slot holding
 * "quickMoveType/field" (client 0x140757520), the way GMS keeps it: {@code 0=0/100000000;1=0/800000000}.
 */
public final class FastTravelFavorites {

    public static final int QUEST_EX = 101079;
    public static final int SAVE_REQUEST = 3;
    public static final int MAX_SLOTS = 10;

    private FastTravelFavorites() {
    }

    /** The rows the client sent, in bar order (the handler reads {@code int count, int row...}). */
    public static void save(Char chr, List<Integer> rows) {
        ClientRecordHandler.setQuestEx(chr, QUEST_EX, recordValue(rows, EtcData.getContentsGuideFields()));
    }

    /** The record for these rows in order; rows the guide data doesn't list are left out. */
    static String recordValue(List<Integer> rows, Map<Integer, int[]> guideFields) {
        StringBuilder value = new StringBuilder();
        int slot = 0;
        for (int row : rows) {
            int[] place = guideFields.get(row);
            if (place == null || slot >= MAX_SLOTS) {
                continue;
            }
            if (slot > 0) {
                value.append(';');
            }
            value.append(slot++).append('=').append(place[0]).append('/').append(place[1]);
        }
        return value.toString();
    }
}
