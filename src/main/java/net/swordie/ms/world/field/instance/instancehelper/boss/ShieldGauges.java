package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Boss shields with a gauge (MOB_PERCENT_AND_MAX: percent left and the gauge's max): the shield takes damage before
 * the boss's HP. The gauge counts in the boss's HP gauge layers (Mob.gaugeLength): a gauge of x holds x times the
 * layers in damage. A broken shield stays until its life ends and answers every attack with the gauge at 0.
 */
final class ShieldGauges {

    enum Style {
        /** Lotus's barrier: breaking resets endStat with the gauge at 0; running out unbroken also drops the max to 0. */
        BARRIER,
        /** Kaling's white shields: the gauge goes to 0 alone; endStat is reset when the shield's life ends. */
        CURRENT
    }

    static final class Shield {
        private final long total;
        private final long gaugeMax;
        private final MobStat endStat;
        private final Style style;
        private long left;
        private int percent = 100;

        private Shield(long total, long gaugeMax, MobStat endStat, Style style) {
            this.total = total;
            this.left = total;
            this.gaugeMax = gaugeMax;
            this.endStat = endStat;
            this.style = style;
        }
    }

    private final Map<Integer, Shield> shields = new ConcurrentHashMap<>();

    /** The damage a gauge of gaugeMax holds on this mob. */
    static long capacity(Mob mob, long gaugeMax) {
        return gaugeMax * Math.max(1, Mob.gaugeLength(mob.getTemplateId()));
    }

    /** Raises a shield; returns it for {@link #expire}, or null when nothing was raised. */
    Shield raise(Mob mob, long gaugeMax, Map<MobStat, Option> stats, MobStat endStat, Style style) {
        if (mob == null || mob.getField() == null || gaugeMax <= 0) {
            return null;
        }
        Shield shield = new Shield(capacity(mob, gaugeMax), gaugeMax, endStat, style);
        shields.put(mob.getObjectId(), shield);
        for (Map.Entry<MobStat, Option> e : stats.entrySet()) {
            mob.getTemporaryStat().addStatOptions(e.getKey(), e.getValue());
        }
        mob.getField().broadcastPacket(mob.getTemporaryStat().statSetPacket((short) 0));
        mob.getField().broadcastPacket(MobPool.percentAndMax(mob.getObjectId(), 100, gaugeMax));
        return shield;
    }

    boolean has(Mob mob) {
        return mob != null && shields.containsKey(mob.getObjectId());
    }

    /** The damage the mob's shield still holds; 0 without one. */
    long left(Mob mob) {
        Shield s = mob == null ? null : shields.get(mob.getObjectId());
        if (s == null) {
            return 0;
        }
        synchronized (s) {
            return s.left;
        }
    }

    /** Takes the shield off without a packet: the client keeps the gauge and the stat as they were. */
    void drop(Mob mob) {
        if (mob != null) {
            shields.remove(mob.getObjectId());
        }
    }

    /** Takes an attack's damage into the shield; returns how much of it the shield took. */
    long absorb(Mob mob, long damage) {
        Shield s = mob == null || damage <= 0 ? null : shields.get(mob.getObjectId());
        if (s == null || mob.getField() == null) {
            return 0;
        }
        long taken;
        int percent;
        synchronized (s) {
            taken = Math.min(s.left, damage);
            s.left -= taken;
            percent = (int) Math.ceil(s.left * 100.0 / s.total);
            if (percent == s.percent && s.left > 0) {
                return taken;
            }
            s.percent = percent;
        }
        if (s.left > 0) {
            mob.getField().broadcastPacket(MobPool.percentAndMax(mob.getObjectId(), percent, s.gaugeMax));
        } else {
            sendEmpty(mob, s);
        }
        return taken;
    }

    /** The shield's life ended, broken or not. */
    void expire(Mob mob, Shield shield) {
        if (mob == null || shield == null || !shields.remove(mob.getObjectId(), shield) || mob.getField() == null) {
            return;
        }
        if (shield.style == Style.CURRENT) {
            mob.getField().broadcastPacket(MobPool.percentAndMax(mob.getObjectId(), 0, shield.gaugeMax));
            mob.getTemporaryStat().removeMobStat(shield.endStat);
        } else if (shield.left > 0) {
            mob.getTemporaryStat().removeMobStat(shield.endStat);
            mob.getField().broadcastPacket(MobPool.percentAndMax(mob.getObjectId(), 0, 0));
        }
    }

    private static void sendEmpty(Mob mob, Shield s) {
        if (s.style == Style.BARRIER) {
            mob.getTemporaryStat().removeMobStat(s.endStat);
        }
        mob.getField().broadcastPacket(MobPool.percentAndMax(mob.getObjectId(), 0, s.gaugeMax));
    }
}
