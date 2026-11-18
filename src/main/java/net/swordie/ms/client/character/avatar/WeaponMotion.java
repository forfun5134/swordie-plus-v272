package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;

/**
 * The cash weapon motion picked in the Decoration Inventory (0 default, 1 one-handed, 2 two-handed, 3 gun; client
 * 0x141ea2c30). The client keeps it in quest-ex 27042 "use=N" and builds its own look from that record (0x14079cf20);
 * other players read it from the look (+0x473).
 */
public final class WeaponMotion {

    public static final int QUEST_EX = 27042;
    private static final String KEY = "use";
    private static final int MAX = 3;

    private WeaponMotion() {
    }

    public static boolean isValid(int motion) {
        return motion >= 0 && motion <= MAX;
    }

    public static String recordValue(int motion) {
        return KEY + "=" + motion;
    }

    public static int of(Char chr) {
        Quest quest = chr.getQuestManager() == null ? null : chr.getQuestManager().getQuestById(QUEST_EX);
        String value = quest == null ? null : quest.getProperty(KEY);
        if (value == null) {
            return 0;
        }
        try {
            int motion = Integer.parseInt(value.trim());
            return isValid(motion) ? motion : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void refreshLook(Char chr) {
        chr.getAvatarData().getAvatarLook().setWeaponMotion(of(chr));
    }
}
