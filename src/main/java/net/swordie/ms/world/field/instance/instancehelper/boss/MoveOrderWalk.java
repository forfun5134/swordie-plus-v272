package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobMoveAction;
import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.life.mob.MobRequestResult;
import net.swordie.ms.life.mob.MobRequestResult.MoveMode;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

/**
 * A boss the client never moves itself: the server walks it along its foothold and sends move orders
 * (MOB_REQUEST_RESULT type 0). GMS v272 Lotus (Quanah World Bosses 22:33:01-22:35:41) and Baldrix phase 1 (End Bosses
 * 18:48:15-18:52:00) walk about 80 px/s for Mob.wz speed -20, 1-3 s between orders. The walk holds while a pattern runs
 * and goes on the same way after it; GMS sends no stop first, the run start carries the position.
 */
final class MoveOrderWalk {

    private static final int PX_PER_S_AT_SPEED_0 = 100;
    private static final int TURN_MIN_MS = 1000, TURN_MAX_MS = 3000;
    // ticks run every 250 ms; a longer gap (no player in the map, a phase change) does not move it further
    private static final long MAX_STEP_MS = 500;
    private static final MoveMode[] MODES = MoveMode.values();
    private Mob walker;
    private MoveMode walking = MoveMode.STOP;
    private long walkedAt, nextTurnAt;

    static int pxPerSecond(int wzSpeed) {
        return Math.max(0, PX_PER_S_AT_SPEED_0 * (100 + wzSpeed) / 100);
    }

    synchronized void tick(Field field, Mob body, long now) {
        if (walker != body) {
            walker = body;
            walking = MoveMode.STOP;
            walkedAt = now;
            nextTurnAt = now + Util.getRandom(TURN_MIN_MS, TURN_MAX_MS);
            return;
        }
        long ms = Math.min(now - walkedAt, MAX_STEP_MS);
        walkedAt = now;
        if (MobPatternDriver.isRunning(body, now)) {
            nextTurnAt = Math.max(nextTurnAt, now + TURN_MIN_MS);
            return;
        }
        Position at = body.getPosition();
        var fh = field.findFootHoldBelow(at);
        if (fh == null) {
            return;
        }
        MoveMode next = walking;
        if (walking != MoveMode.STOP) {
            int sign = walking == MoveMode.LEFT ? -1 : 1;
            int want = at.getX() + (int) (sign * pxPerSecond(body.getForcedMobStat().getSpeed()) * ms / 1000);
            double[] spot = field.spotAlong(fh.getId(), want);
            if (spot == null) {
                return;
            }
            body.setPosition(new Position((int) spot[0], (int) Math.round(spot[1])));
            if ((int) spot[0] != want) {
                next = walking == MoveMode.LEFT ? MoveMode.RIGHT : MoveMode.LEFT;
            }
        }
        if (next == walking && now >= nextTurnAt) {
            next = MODES[(walking.ordinal() + 1 + Util.getRandom(0, MODES.length - 1)) % MODES.length];
        }
        if (next != walking) {
            walking = next;
            nextTurnAt = now + Util.getRandom(TURN_MIN_MS, TURN_MAX_MS);
            Char target = field.getLifeToControllers().get(body);
            if (target == null && !field.getChars().isEmpty()) {
                target = field.getChars().iterator().next();
            }
            if (walking != MoveMode.STOP) {
                body.setOrderedLeft(walking == MoveMode.LEFT);
                body.setMoveAction(MobMoveAction.MOVE.facing(walking == MoveMode.LEFT));
            }
            field.broadcastPacket(MobPool.requestResult(body.getObjectId(), MobRequestResult.moveOrder(
                    body.getTemplateId(), target == null ? 0 : target.getId(), walking, body.getPosition())));
        }
    }
}
