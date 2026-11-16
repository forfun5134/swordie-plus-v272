package net.swordie.ms.life.mob;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public class ForcedMobStat {
    /** Monsters from this level up enter without the stat block when no logged entry names their template. */
    private static final int ENTER_WITHOUT_FROM_LEVEL = 190;
    private static final int ELITE_PUSHED = 2_100_000_000;
    private static final int ELITE_SPEED = 140;

    /** resources/data/mob-forced-stat.tsv: template, forced (1 when the entry packet carries the stat block) */
    private static final Supplier<Map<Integer, Boolean>> SENT_ON_ENTER = DataTable.cached("mob-forced-stat", t -> {
        Map<Integer, Boolean> m = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.put(r.i("template"), r.i("forced") == 1);
        }
        return m;
    });

    private long maxHP, maxMP, exp, pushed;
    private int pad, mad, pdr, mdr, acc, eva, speed, level, userCount;

    public long getMaxHP() {
        return maxHP;
    }

    public void setMaxHP(long maxHP) {
        this.maxHP = maxHP;
    }

    public long getMaxMP() {
        return maxMP;
    }

    public void setMaxMP(long maxMP) {
        this.maxMP = maxMP;
    }

    public long getExp() {
        return exp;
    }

    public void setExp(long exp) {
        this.exp = exp;
    }

    public int getPad() {
        return pad;
    }

    public void setPad(int pad) {
        this.pad = pad;
    }

    public int getMad() {
        return mad;
    }

    public void setMad(int mad) {
        this.mad = mad;
    }

    public int getPdr() {
        return pdr;
    }

    public void setPdr(int pdr) {
        this.pdr = pdr;
    }

    public int getMdr() {
        return mdr;
    }

    public void setMdr(int mdr) {
        this.mdr = mdr;
    }

    public int getAcc() {
        return acc;
    }

    public void setAcc(int acc) {
        this.acc = acc;
    }

    public int getEva() {
        return eva;
    }

    public void setEva(int eva) {
        this.eva = eva;
    }

    public long getPushed() {
        return pushed;
    }

    public void setPushed(long pushed) {
        this.pushed = pushed;
    }

    public int getSpeed() {
        return speed;
    }

    public void setSpeed(int speed) {
        this.speed = speed;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getUserCount() {
        return userCount;
    }

    public void setUserCount(int userCount) {
        this.userCount = userCount;
    }

    /** Whether the entry packet of this monster carries its stats, as GMS sends them. */
    public boolean sentOnEnter(int templateId) {
        Boolean logged = SENT_ON_ENTER.get().get(templateId);
        return logged != null ? logged : getLevel() < ENTER_WITHOUT_FROM_LEVEL;
    }

    /** template: the Mob.wz stats of the monster's template; the last byte says these stats are those. */
    public void encode(OutPacket outPacket, ForcedMobStat template) {
        encode(outPacket, Util.maxInt(getPushed()), getSpeed() > 0 ? -getSpeed() : getSpeed(), sameStats(template));
    }

    /** An elite's stats as GMS sends them: its own HP and EXP, knock-back 2,100,000,000 and speed 140. */
    public void encodeAsElite(OutPacket outPacket) {
        encode(outPacket, ELITE_PUSHED, ELITE_SPEED, false);
    }

    /**
     * Whether every sent stat is the template's: GMS v272 ends the block with 1 then (2824 of 2824 such entries in
     * the build 272 logs) and 0 for level-scaled or changed monsters (1458, e.g. a Horntail part with 0 EXP).
     */
    boolean sameStats(ForcedMobStat t) {
        return t != null && maxHP == t.maxHP && maxMP == t.maxMP && exp == t.exp && pushed == t.pushed
                && pad == t.pad && mad == t.mad && pdr == t.pdr && mdr == t.mdr && acc == t.acc && eva == t.eva
                && speed == t.speed && level == t.level;
    }

    private void encode(OutPacket outPacket, int pushed, int speed, boolean templateStats) {
        outPacket.encodeLong(getMaxHP());
        outPacket.encodeInt(Util.maxInt(getMaxMP()));
        outPacket.encodeLong(getExp());
        outPacket.encodeInt(getPad());
        outPacket.encodeInt(getMad());
        outPacket.encodeInt(getPdr());
        outPacket.encodeInt(getMdr());
        outPacket.encodeInt(getAcc());
        outPacket.encodeInt(getEva());
        outPacket.encodeInt(pushed);
        outPacket.encodeInt(speed);
        outPacket.encodeInt(getLevel());
        outPacket.encodeInt(getUserCount());
        outPacket.encodeByte(templateStats);
    }

    public ForcedMobStat deepCopy() {
        ForcedMobStat copy = new ForcedMobStat();
        copy.setMaxHP(getMaxHP());
        copy.setMaxMP(getMaxMP());
        copy.setExp(getExp());
        copy.setPad(getPad());
        copy.setMad(getMad());
        copy.setPdr(getPdr());
        copy.setMdr(getMdr());
        copy.setAcc(getAcc());
        copy.setEva(getEva());
        copy.setPushed(getPushed());
        copy.setSpeed(getSpeed());
        copy.setLevel(getLevel());
        copy.setUserCount(getUserCount());
        return copy;
    }
}
