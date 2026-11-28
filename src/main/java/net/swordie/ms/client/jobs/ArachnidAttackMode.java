package net.swordie.ms.client.jobs;

import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.Summon;
import net.swordie.ms.world.field.Field;

import java.util.concurrent.TimeUnit;

/**
 * True Arachnid Reflection's spider (400001040/400001041) "goes into attack mode at set intervals" (String.wz 400001039)
 * only when the server says so: SUMMONED_SEQUENCE_ATTACK type 1 makes the client build the leg list it steps on each
 * summon attack (0x144626d70, 0x1446279a0), type 2 ends it (0x144627850). A mode lasts the summon's
 * summonedSequenceAttack/cycleDelay (5700 ms, the ten leg delays fit in it); the next starts q seconds after.
 */
public final class ArachnidAttackMode {
    static final int ATTACK_MODE_MS = 5700;

    private ArachnidAttackMode() {
    }

    public static void start(Summon spider, int cooldownSec) {
        attackMode(spider, Math.max(0, cooldownSec) * 1000L);
    }

    private static void attackMode(Summon spider, long cooldownMs) {
        if (!isOut(spider)) {
            return;
        }
        spider.getField().broadcastPacket(Summoned.sequenceAttack(spider, true));
        EventManager.addEvent(() -> {
            if (!isOut(spider)) {
                return;
            }
            spider.getField().broadcastPacket(Summoned.sequenceAttack(spider, false));
            EventManager.addEvent(() -> attackMode(spider, cooldownMs), cooldownMs, TimeUnit.MILLISECONDS);
        }, ATTACK_MODE_MS, TimeUnit.MILLISECONDS);
    }

    static boolean isOut(Summon spider) {
        Field field = spider.getField();
        return field != null && field.getLifeByObjectID(spider.getObjectId()) == spider;
    }
}
