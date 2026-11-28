package net.swordie.ms.life.mob.boss.papulatus;

import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;

/**
 * Papulatus's CHANGE_PHASE numbers as GMS sends them.
 * <p>
 * Chaos: the clock (8500021) goes 21 / 22 / 23 as its HP drops (GMS v271 gates: crossed between 86.6-100%,
 * 66.4-74.7% and 40.9-53%, so 90 / 70 / 50) and 24 when it dies; Papulatus (8500022) gets 25 when he appears and 26
 * when he dies.
 * <p>
 * Normal: the clock (8500011) gets 11 as it appears and 14 when it dies; Papulatus (8500012) gets 15 when he appears
 * and 16 when he dies (GMS v272, two Normal clears: no 12 or 13 in either). GMS sends the appearing phases a moment
 * after the mob enters: 11 after 262 and 337 ms, 15 after 551 and 436 ms.
 */
public final class PapulatusPhases {
    private static final int NORMAL_CLOCK = 8500011;
    private static final int NORMAL_PAPULATUS = 8500012;
    private static final int CHAOS_CLOCK = 8500021;
    private static final int CHAOS_PAPULATUS = 8500022;
    private static final int[][] CLOCK_GATES = {{50, 23}, {70, 22}, {90, 21}};

    private PapulatusPhases() {
    }

    public static void onDamaged(Mob mob) {
        if (mob.getTemplateId() != CHAOS_CLOCK || mob.getHp() <= 0) {
            return;
        }
        double perc = mob.getHp() * 100D / Math.max(1, mob.getMaxHp());
        for (int[] gate : CLOCK_GATES) {
            if (perc <= gate[0]) {
                if (mob.getPhase() < gate[1]) {
                    mob.changePhase(gate[1]);
                }
                return;
            }
        }
    }

    public static void onSpawn(Mob mob) {
        int phase = spawnPhase(mob.getTemplateId());
        if (phase <= 0) {
            return;
        }
        int delay = spawnPhaseDelayMs(mob.getTemplateId());
        Field field = mob.getField();
        if (delay <= 0 || field == null) {
            mob.changePhase(phase);
            return;
        }
        EventManager.addEvent(() -> {
            if (mob.getField() == field && field.getMobs().contains(mob)) {
                mob.changePhase(phase);
            }
        }, delay);
    }

    public static void onDeath(Mob mob) {
        int phase = deathPhase(mob.getTemplateId());
        if (phase > 0) {
            mob.changePhase(phase);
        }
    }

    /** The phase GMS gives the mob as it appears, 0 for none. */
    static int spawnPhase(int templateId) {
        return switch (templateId) {
            case NORMAL_CLOCK -> 11;
            case NORMAL_PAPULATUS -> 15;
            case CHAOS_PAPULATUS -> 25;
            default -> 0;
        };
    }

    /** How long after the mob enters GMS sends its appearing phase. */
    static int spawnPhaseDelayMs(int templateId) {
        return switch (templateId) {
            case NORMAL_CLOCK -> 260;
            case NORMAL_PAPULATUS -> 550;
            default -> 0;
        };
    }

    /** The phase GMS gives the mob as it dies, 0 for none. */
    static int deathPhase(int templateId) {
        return switch (templateId) {
            case NORMAL_CLOCK -> 14;
            case NORMAL_PAPULATUS -> 16;
            case CHAOS_CLOCK -> 24;
            case CHAOS_PAPULATUS -> 26;
            default -> 0;
        };
    }
}
