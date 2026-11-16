package net.swordie.ms.client.character.keys;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;

import java.util.List;

/**
 * The key window's presets: one key map each (list index = preset), sent in FUNC_KEY_MAPPED_MAN_INIT. The window shows
 * 1-3 (0-2). The active one is quest-ex ACTIVE_RECORD "no": the client switches when it changes and reads it at login
 * (0x143816340). Beast Tamer keeps one map per beast mode instead. Based on presets contributed by irohn (from GitLab).
 */
public final class KeyPresets {

    public static final int COUNT = 4;
    public static final int ACTIVE_RECORD = 100972;
    private static final String ACTIVE_KEY = "no";
    private static final int CLASSIC_PRESET = 1;
    private static final int ALTERNATIVE_PRESET = 2;
    private static final int CLASSIC_KEY_SETTING = 1;

    private KeyPresets() {
    }

    /** The preset's key map, made from its default keys on first use (a save only sends the keys that changed). */
    public static FuncKeyMap map(Char chr, int preset) {
        if (preset < 0 || preset >= COUNT) {
            return null;
        }
        List<FuncKeyMap> maps = chr.getFuncKeyMap();
        while (maps.size() <= preset) {
            maps.add(FuncKeyMap.getDefaultMapping(defaultKeySetting(maps.size())));
        }
        return maps.get(preset);
    }

    /**
     * The built-in layout a preset starts from: a new character's presets 2 and 3 (index 1, 2) are the client's
     * classic and alternative layouts, whatever layout was picked for the first.
     */
    public static int defaultKeySetting(int preset) {
        return preset == ALTERNATIVE_PRESET ? FuncKeyMap.ALTERNATIVE_KEY_SETTING : CLASSIC_KEY_SETTING;
    }

    /** Whether a preset the character has no map for is sent with its default keys rather than as empty. */
    public static boolean sendsDefault(int preset) {
        return preset == CLASSIC_PRESET || preset == ALTERNATIVE_PRESET;
    }

    /** @return the active preset record to send, or null for a preset out of range */
    public static Quest select(Char chr, int preset) {
        if (preset < 0 || preset >= COUNT) {
            return null;
        }
        Quest q = chr.getQuestManager().getOrCreateQuestById(ACTIVE_RECORD);
        if (q != null) {
            q.convertQRValueToProperties();
            q.setProperty(ACTIVE_KEY, preset);
        }
        return q;
    }
}
