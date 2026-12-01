package net.swordie.ms.world.field.instance.instancehelper.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.client.character.events.SpecterBossAi;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * Specter Blast, Operation Ultima's mini-game (Inside the Mind, 993301100-993301600): Omega Specter's death clears the run, and the run goes on the event's record 600557 (the Event List entry's
 * alert reads ecnt and bestCt).
 */
public final class SpecterBlastInstanceHelper extends InstanceHelper {

    public static final int ENTRANCE = 993301100;
    public static final int FIRST_STAGE = 993301200;
    public static final int FINAL_STAGE = 993301600;
    public static final int ESCAPE = 993301701;
    public static final int OMEGA_SPECTER = 9834786;
    public static final int RECORD = 600557;
    /** ecnt: the Event List alert counts it against 2 / 4: the EXP rewards received (SpecterBlast.syncEventList). */
    public static final String ENTRIES = "ecnt";
    public static final String BEST_TIME = "bestCt";
    public static final String MEDAL_CLAIMED = "r3";
    public static final int MEDAL = 1143590;
    /** Eqp 1143590 "clear Specter Blast within 390 seconds"; the Event List alert's bestCt <= 390. */
    public static final int MEDAL_SECONDS = 390;
    static final int CLEAR_EXIT_SECONDS = 5;

    private final long startMillis;
    private volatile boolean cleared;
    /** the shortest time between two monster waves in a room (GMS ~7 s) */
    static final long RESPAWN_MS = 4000;
    static final long WAVE_WINDOW_MS = 1000;
    private final Map<Integer, Long> lastWave = new ConcurrentHashMap<>();

    public SpecterBlastInstanceHelper() {
        this(System.currentTimeMillis());
    }

    SpecterBlastInstanceHelper(long startMillis) {
        this.startMillis = startMillis;
    }

    public static boolean isField(int fieldId) {
        return fieldId >= ENTRANCE && fieldId <= FINAL_STAGE && fieldId % 100 == 0;
    }

    @Override
    public boolean usesField(int fieldId) {
        return isField(fieldId);
    }

    @Override
    public boolean canRespawnMobs(Field field) {
        return canRespawnMobs(field, System.currentTimeMillis());
    }

    boolean canRespawnMobs(Field field, long now) {
        // GMS: a room's monsters come back together in waves. MobGen asks once per spawn point,
        // so every point asking inside WAVE_WINDOW_MS of the wave's start joins it
        Long start = lastWave.get(field.getId());
        if (start != null && now - start < WAVE_WINDOW_MS) {
            return true;
        }
        if (start != null && now - start < RESPAWN_MS) {
            return false;
        }
        lastWave.put(field.getId(), now);
        return true;
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        if (newField != null && newField.getId() >= FIRST_STAGE && isField(newField.getId())) {
            SpecterBlast.applyLook(chr);
        } else {
            SpecterBlast.removeLook(chr);
        }
    }

    @Override
    public void onChrRemoved(Char chr) {
        super.onChrRemoved(chr);
        SpecterBlast.removeLook(chr);
    }

    @Override
    public void onMobSpawn(Field field, Mob mob) {
        super.onMobSpawn(field, mob);
        if (SpecterBossAi.isBoss(mob.getTemplateId())) {
            SpecterBossAi.start(field, mob); // the client runs a boss's tree only on the server's orders (GMS)
        }
    }

    @Override
    public void onMobDeath(Field field, Mob mob) {
        SpecterBossAi.stop(mob);
        if (mob.getTemplateId() != OMEGA_SPECTER || field.getId() != FINAL_STAGE || cleared) {
            return;
        }
        cleared = true;
        int seconds = clearSeconds(System.currentTimeMillis());
        List<Char> chars = List.copyOf(field.getChars());
        for (Char chr : chars) {
            int best = bestTime(intValue(chr, BEST_TIME), seconds);
            put(chr, BEST_TIME, best);
            chr.chatMessage("[Specter Blast] Cleared in %d seconds. Best: %d seconds.", seconds, best);
        }
        Instance instance = getInstance();
        addTimer(EventManager.addEvent(() -> {
            for (Char chr : chars) {
                if (chr.getInstance() == instance) {
                    instance.removeChar(chr, ESCAPE, 0, true, false);
                }
            }
        }, CLEAR_EXIT_SECONDS, TimeUnit.SECONDS));
    }

    public int clearSeconds(long nowMillis) {
        return (int) Math.max(1, Math.ceilDiv(nowMillis - startMillis, TimeUnit.SECONDS.toMillis(1)));
    }

    public static int bestTime(int best, int seconds) {
        return best <= 0 ? seconds : Math.min(best, seconds);
    }

    public static boolean medalEarned(int best) {
        return best > 0 && best <= MEDAL_SECONDS;
    }

    public static int intValue(Char chr, String key) {
        Quest quest = chr.getQuestManager().getQuestById(RECORD);
        String value = quest == null ? null : quest.getProperty(key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void putValue(Char chr, String key, int value) {
        put(chr, key, value);
    }

    private static void put(Char chr, String key, int value) {
        Quest quest = chr.getQuestManager().putExKeys(RECORD, Map.of(key, String.valueOf(value)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }
}
