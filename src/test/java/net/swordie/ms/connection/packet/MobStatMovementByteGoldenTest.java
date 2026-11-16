package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * The movement byte counts the mob's stat sets and resets that carried it; the calcDamageStatIndex before it rises by
 * one on every set and reset (Mechanic Skills 13:25:46.668-13:25:48.713: 3, 4, 5, 6).
 */
public class MobStatMovementByteGoldenTest {

    private static final int MOB_TEMPLATE = 8600000;
    private static final int MOB_OID = 0x008D7D11;
    private static final int ROCK_N_SHOCK = 35111002;
    private static final int FREEZE_MS = 1000;
    private static final short FIRST_DELAY = 301;
    private static final short SECOND_DELAY = 250;
    private static final byte CALC_INDEX_BEFORE = 2;
    private static final int POISON_SKILL = 14001021;
    private static final int POISON_DAMAGE = 60;
    private static final int GMS_V272_FREEZE_SKILL = 192121042;
    private static final int GMS_V272_FREEZE_MS = 10000;
    private static final short GMS_V272_FREEZE_DELAY = 112;

    private static Option freeze() {
        Option o = new Option(1, ROCK_N_SHOCK, FREEZE_MS);
        o.setInMillis(true);
        return o;
    }

    private static OutPacket set(Mob mob, short delay) {
        MobTemporaryStat mts = mob.getTemporaryStat();
        Option o = freeze();
        mts.getNewStatVals().put(MobStat.Freeze, o);
        mts.getCurrentStatVals().put(MobStat.Freeze, o);
        return mts.statSetPacket(delay);
    }

    private static OutPacket reset(Mob mob) {
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.getRemovedStatVals().put(MobStat.Freeze, mts.getCurrentStatVals().remove(MobStat.Freeze));
        return mts.statResetPacket(null);
    }

    /** v272 client 0x140e06b5e, 0x140e06b6c: Freeze reads two ints after the n/r/t block. */
    @Test
    public void freezeCarriesTheSecondIntTheV272ClientReads() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(MOB_OID);
        mob.setCalcDamageIndex(CALC_INDEX_BEFORE);
        String head = "117D8D00" + "00080000" + "00".repeat(16);
        String freeze = "01000000" + "5AC01702" + "0200" + "00000000" + "00000000";
        assertBytes("D906" + head + freeze + "2D01" + "03" + "01", set(mob, FIRST_DELAY));
    }

    /** GMS v272, a Lethe skill freezing a monster for 10 seconds and the reset after it. */
    @Test
    public void freezeSetAndResetMatchGmsV272() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(0x00407ACB);
        mob.setCalcDamageIndex((byte) 1);
        MobTemporaryStat mts = mob.getTemporaryStat();
        Option o = new Option(1, GMS_V272_FREEZE_SKILL, GMS_V272_FREEZE_MS);
        o.setInMillis(true);
        mts.getNewStatVals().put(MobStat.Freeze, o);
        mts.getCurrentStatVals().put(MobStat.Freeze, o);
        String head = "CB7A4000" + "00080000" + "00".repeat(16);
        assertBytes("D906" + head + "01000000 D288730B 1400 00000000 00000000 7000 02 01",
                mts.statSetPacket(GMS_V272_FREEZE_DELAY));
        assertBytes("DA06" + head + "03 02", reset(mob));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void freezeSetsAndResetsCountUp() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(MOB_OID);
        mob.setCalcDamageIndex(CALC_INDEX_BEFORE);
        String head = "117D8D00" + "00080000" + "00".repeat(16);
        String freeze = "01000000" + "5AC01702" + "0200" + "00000000";
        assertBytes("D906" + head + freeze + "2D01" + "03" + "01", set(mob, FIRST_DELAY));
        assertBytes("DA06" + head + "04" + "02", reset(mob));
        assertBytes("D906" + head + freeze + "FA00" + "05" + "03", set(mob, SECOND_DELAY));
        assertBytes("DA06" + head + "06" + "04", reset(mob));
    }

    @Test
    public void poisonKeepsTheCalcDamageIndex() {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setObjectId(MOB_OID);
        MobTemporaryStat mts = mob.getTemporaryStat();
        Option poison = new Option(POISON_DAMAGE, POISON_SKILL, FREEZE_MS);
        mts.getNewStatVals().put(MobStat.Poison, poison);
        mts.getCurrentStatVals().put(MobStat.Poison, poison);
        mts.statSetPacket(FIRST_DELAY);
        Assert.assertEquals(1, mob.getCalcDamageIndex());
        mts.getNewStatVals().clear();
        set(mob, FIRST_DELAY);
        Assert.assertEquals(2, mob.getCalcDamageIndex());
    }
}
