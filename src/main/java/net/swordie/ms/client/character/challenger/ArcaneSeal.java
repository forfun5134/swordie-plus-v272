package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.ResetClock;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Arcane Seal (Event List, Challenger World group; window UIMake 1558, UI.wz UIWindowEvent3.img 2506MysticSeal):
 * Participate completes [Challenger] Arcane Seal and sets up the seal record its window reads, as GMS v272 does
 * (gms-1115-v272-bowmaster 1355 Channel 1 15:09:02.725-15:09:02.852); the window's own actions are not built.
 */
public final class ArcaneSeal {

    public static final int WINDOW = 1558;
    static final int QUEST = 102456;
    static final int RECORD = 600548;
    static final int MIN_LEVEL = 200;
    private static final String QUEST_TYPE = "2";
    /** The window's seal-breaking count at the start (its "3 / 20"). */
    static final int START_RODS = 3;
    private static final String DATE = "yyMMdd";

    private ArcaneSeal() {
    }

    public static boolean started(Char chr) {
        return chr.getQuestManager().hasQuestCompleted(QUEST);
    }

    /** The seal record as GMS fills it, key by key in its order. */
    static Map<String, String> startRecord(Char chr) {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put("CID", String.valueOf(chr.getId()));
        keys.put("e", "0");
        keys.put("enchant", "0");
        keys.put("energy", "0");
        keys.put("equip", "0");
        keys.put("l", "0");
        keys.put("ldate", ResetClock.today(DATE));
        keys.put("n", "0");
        keys.put("r", "0");
        keys.put("rod", String.valueOf(START_RODS));
        keys.put("start", "1");
        keys.put("u", "0");
        return keys;
    }

    /** Participate: the quest, its type, the seal record, the window and the quest complete effect. */
    public static void start(Char chr) {
        if (started(chr) || chr.getLevel() < MIN_LEVEL || !ChallengerWorld.isChallenger(chr)) {
            open(chr);
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        sm.completeQuestNoRewards(QUEST);
        sm.setQRValue(QUEST, "type", QUEST_TYPE);
        startRecord(chr).forEach((key, value) -> sm.setQRValue(RECORD, key, value));
        chr.write(FieldPacket.openUI(WINDOW));
        chr.write(UserPacket.effect(Effect.questCompleteEffect()));
    }

    public static void open(Char chr) {
        chr.write(FieldPacket.openUI(WINDOW));
    }
}
