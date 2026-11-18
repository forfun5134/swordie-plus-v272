package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;

import java.util.StringJoiner;

/**
 * The Decoration Inventory's Effect Settings: ten on/off flags a look carries (272 client 0x1407f24c0 reads them, one
 * byte each; a new look has all ten on). Kept as a bit mask, flag i in bit i.
 * The client builds its own look from quest-ex 27044 (0x1407d2930, keys in flag order 0x1407f1f40: a missing key or a
 * value that isn't a number is on), so the record is what survives a field change; other players read the look.
 */
public final class ItemEffectSetting {

    public static final int FLAGS = 10;
    public static final int ALL_SHOWN = (1 << FLAGS) - 1;
    public static final int QUEST_EX = 27044;
    private static final String[] KEYS = {"wp_normal", "wp_jump", "wp_particle", "cape", "wp_hide", "cap", "floating",
            "pet_giant", "pet_angry", "pet_particle"};

    private ItemEffectSetting() {
    }

    public static int withFlag(int mask, int flag, boolean on) {
        return on ? mask | 1 << flag : mask & ~(1 << flag);
    }

    public static void encode(OutPacket outPacket, int mask) {
        for (int i = 0; i < FLAGS; i++) {
            outPacket.encodeByte((mask >> i & 1) != 0);
        }
    }

    public static int sanitize(int mask) {
        return mask & ALL_SHOWN;
    }

    public static String recordValue(int mask) {
        StringJoiner joiner = new StringJoiner(";");
        for (int i = 0; i < FLAGS; i++) {
            joiner.add(KEYS[i] + "=" + (mask >> i & 1));
        }
        return joiner.toString();
    }

    public static int fromRecord(String value) {
        int mask = ALL_SHOWN;
        if (value == null) {
            return mask;
        }
        for (String pair : value.split(";")) {
            int eq = pair.indexOf('=');
            if (eq < 0) {
                continue;
            }
            int flag = flagOf(pair.substring(0, eq));
            if (flag >= 0) {
                mask = withFlag(mask, flag, !isZero(pair.substring(eq + 1)));
            }
        }
        return mask;
    }

    private static int flagOf(String key) {
        for (int i = 0; i < FLAGS; i++) {
            if (KEYS[i].equals(key)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isZero(String number) {
        try {
            return Integer.parseInt(number.trim()) == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public static int of(Char chr) {
        Quest quest = chr.getQuestManager() == null ? null : chr.getQuestManager().getQuestById(QUEST_EX);
        return fromRecord(quest == null ? null : quest.exMessageValue());
    }

    public static void refreshLook(Char chr) {
        AvatarData avatarData = chr.getAvatarData();
        if (avatarData == null || avatarData.getAvatarLook() == null) {
            return;
        }
        int mask = of(chr);
        avatarData.getAvatarLook().setEffectSetting(mask);
        if (avatarData.getZeroAvatarLook() != null) {
            avatarData.getZeroAvatarLook().setEffectSetting(mask);
        }
    }
}
