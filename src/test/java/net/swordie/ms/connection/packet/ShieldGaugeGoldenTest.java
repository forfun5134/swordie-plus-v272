package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobEffect;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Ignore;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * Lotus's barrier, the Kaling Perils' white shield and the Black Mage knights' shield: the stat set, the gauge, the
 * reset, as GMS sends them (Black Mage: First Adversary Easy 21:57:16.884).
 */
public class ShieldGaugeGoldenTest {

    private static final int LOTUS = 8881100;
    private static final int HUNDUN = 8880902;
    private static final int AEONIAN_RISE = 8880500;
    private static final int MOB_OID = 0x00123456;
    private static final String OID = "56341200";

    private static OutPacket set(Mob mob, int calcIndex, MobStat stat, Option o) {
        mob.setCalcDamageIndex((byte) (calcIndex - 1));
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.getNewStatVals().put(stat, o);
        mts.getCurrentStatVals().put(stat, o);
        return mts.statSetPacket((short) 0);
    }

    private static OutPacket reset(Mob mob, int calcIndex, MobStat stat) {
        mob.setCalcDamageIndex((byte) (calcIndex - 1));
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.getRemovedStatVals().put(stat, mts.getCurrentStatVals().remove(stat));
        return mts.statResetPacket(null);
    }

    @Test
    @Ignore("needs v272 bytes")
    public void lotusBarrier() {
        Mob mob = new Mob(LOTUS);
        mob.setObjectId(MOB_OID);
        Option barrier = new Option();
        barrier.xOption = 90;
        barrier.yOption = 100000006;
        barrier.zOption = 42;
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.getNewStatVals().put(MobStat.ShieldGauge, new Option());
        mts.getCurrentStatVals().put(MobStat.ShieldGauge, new Option());
        assertBytes("D906" + OID + "000000000000000000000000" + "0A000000" + "00000000"
                        + "5A000000" + "06E1F505" + "2A00" + "0000" + "02",
                set(mob, 2, MobStat.PatternBarrier, barrier));
        assertBytes("2A07" + OID + "64000000" + "A037A00000000000", MobPool.percentAndMax(MOB_OID, 100, 10_500_000));
        assertBytes("2A07" + OID + "5E000000" + "A037A00000000000", MobPool.percentAndMax(MOB_OID, 94, 10_500_000));
        assertBytes("DA06" + OID + "000000000000000000000000" + "08000000" + "00000000" + "03",
                reset(mob, 3, MobStat.PatternBarrier));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void kalingWhiteShield() {
        Mob mob = new Mob(HUNDUN);
        mob.setObjectId(MOB_OID);
        assertBytes("D906" + OID + "000000000000000000000000" + "02000000" + "00000000" + "0000" + "0C",
                set(mob, 12, MobStat.ShieldGauge, new Option()));
        assertBytes("2A07" + OID + "64000000" + "406F400100000000", MobPool.percentAndMax(MOB_OID, 100, 21_000_000));
        assertBytes("2A07" + OID + "00000000" + "406F400100000000", MobPool.percentAndMax(MOB_OID, 0, 21_000_000));
    }

    @Test
    @Ignore("needs v272 bytes")
    public void blackMageKnightShield() {
        Mob mob = new Mob(AEONIAN_RISE);
        mob.setObjectId(MOB_OID);
        assertBytes("D906" + OID + "000000000000000000000000" + "02000000" + "00000000" + "0000" + "0F",
                set(mob, 15, MobStat.ShieldGauge, new Option()));
        assertBytes("2A07" + OID + "64000000" + "40787D0100000000", MobPool.percentAndMax(MOB_OID, 100, 25_000_000));
        assertBytes("2B07" + OID + "01" + "2A00" + hex("UI/UIWindow8.img/BlackMageShield/mobEffect") + "01000000"
                        + "01" + "2000" + hex("Sound/MobEtc.img/BlackMageShield")
                        + "01" + "2B00" + hex("UI/UIWindow8.img/BlackMageShield/mobEffect0") + "FFFFFFFF" + "00" + "00",
                MobPool.effects(MOB_OID, List.of(
                        new MobEffect("UI/UIWindow8.img/BlackMageShield/mobEffect", 1, "Sound/MobEtc.img/BlackMageShield"),
                        new MobEffect("UI/UIWindow8.img/BlackMageShield/mobEffect0", -1, null))));
    }

    private static String hex(String s) {
        StringBuilder sb = new StringBuilder();
        for (byte b : s.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
