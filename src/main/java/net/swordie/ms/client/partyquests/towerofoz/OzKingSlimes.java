package net.swordie.ms.client.partyquests.towerofoz;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.MobGen;
import net.swordie.ms.world.field.instance.Instance;

import java.util.concurrent.ScheduledFuture;

/**
 * 6F's King Slimes (GMS 272): one is there from the start and comes back 30 s after it is gone, with a blue line;
 * another comes on the floor's timer, with a system line and Alicia's notice. Each appears at one of the floor's
 * monster spawn points and leaves after its Mob.wz removeAfter.
 */
public final class OzKingSlimes implements Runnable {

    static final int FLOOR = 6;
    private static final String KEY = "F6_KingSlimes";

    private final Field field;
    private Mob returning;
    private long returnAt;
    private long nextTimed;
    private ScheduledFuture<?> tick;

    private OzKingSlimes(Field field, long now) {
        this.field = field;
        this.returnAt = now;
        this.nextTimed = now + OzConstants.KING_SLIME_TIMED_FIRST_MS;
    }

    /** once per floor visit, for the first of the run to enter it */
    static synchronized void start(Instance instance, Field field) {
        if (field == null || instance.getProperty(KEY) instanceof OzKingSlimes running && running.field == field) {
            return;
        }
        var slimes = new OzKingSlimes(field, System.currentTimeMillis());
        instance.addProperty(KEY, slimes);
        slimes.tick = EventManager.addFixedRateEvent(slimes, OzConstants.KING_SLIME_TICK_MS, OzConstants.KING_SLIME_TICK_MS);
    }

    @Override
    public synchronized void run() {
        if (field.getChars().isEmpty()) {
            tick.cancel(false);
            return;
        }
        long now = System.currentTimeMillis();
        if (returning != null && (!returning.isAlive() || !field.getMobs().contains(returning))) {
            returning = null;
            returnAt = now + OzConstants.KING_SLIME_RETURN_MS;
        }
        if (returning == null && now >= returnAt) {
            returning = spawn();
            if (returning == null) {
                returnAt = now + OzConstants.KING_SLIME_RETURN_MS;
            } else {
                field.broadcastPacket(WvsContext.broadcastMsg(BroadcastMsg.blueChat(OzConstants.KING_SLIME_LINE)));
            }
        }
        if (now >= nextTimed) {
            nextTimed = now + OzConstants.KING_SLIME_TIMED_MS;
            field.broadcastPacket(WvsContext.message(MessagePacket.systemMessage(OzConstants.KING_SLIME_LINE)));
            if (spawn() != null) {
                field.broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia,
                        OzConstants.KING_SLIME_NOTICE, OzConstants.EVENT_NOTICE_MS));
            }
        }
    }

    private Mob spawn() {
        var gens = field.getMobGens();
        if (gens.isEmpty()) {
            return null;
        }
        MobGen gen = Util.getRandomFromCollection(gens);
        return field.spawnMob(OzConstants.KING_SLIME, gen.getX(), gen.getCy(), false, 0);
    }
}
