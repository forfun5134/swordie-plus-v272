package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.connection.packet.BattlesimPacket;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** A floor's environment and the bar it shows, as the GMS v272 run has them (Quanah World Bosses 22:00:28-22:03:50). */
public class BattlesimFloorEffectsGoldenTest {

    private static final int BAR = 139;
    private static final String RECORD_TAIL = "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000";

    private static String record(String skill, String state) {
        return "0100" + skill + state + RECORD_TAIL;
    }

    /** 22:00:28.464 1/1/0, 22:01:29.367 3/2/6, 22:03:00.774 6/2/4 (69482 mainEffect, effectCount, subEffect). */
    @Test
    public void theFloorsEffectsAsTheRecordHasThem() {
        BattlesimFloorEffects effects = new BattlesimFloorEffects();
        effects.set(1, 0);
        Assert.assertEquals(1, effects.mainEffect());
        Assert.assertEquals(1, effects.effectCount());
        Assert.assertEquals(0, effects.subEffect());
        Assert.assertTrue(effects.has(BattlesimFloorEffects.BLOOD_FOR_BLOOD));
        effects.set(3, 6);
        Assert.assertEquals(2, effects.effectCount());
        Assert.assertTrue(effects.has(BattlesimFloorEffects.PROTECTIVE_SHIELD));
        effects.set(6, 4);
        Assert.assertEquals(6, effects.mainEffect());
        Assert.assertEquals(4, effects.subEffect());
        Assert.assertTrue(effects.has(80013308));
        effects.clearFloor();
        Assert.assertEquals(0, effects.effectCount());
    }

    /**
     * 22:01:29.367-22:03:50.129: each change lists every shown skill in id order, a hidden one a last time with 0;
     * 22:03:43.502 (Broken Heart taken on floor 4) byte for byte.
     */
    @Test
    public void theBarAsGmsUpdatesIt() {
        BattlesimBar bar = new BattlesimBar();
        bar.set(80013309, BattlesimPacket.SHOWN);
        assertBytes("7809" + "8B000000" + record("FDE7C404", "01") + record("01E8C404", "01") + "00",
                BattlesimPacket.skillBarRecords(BAR, bar.set(BattlesimFloorEffects.HARDSHIP, 1)));
        assertBytes("7809" + "8B000000" + record("FDE7C404", "00") + record("01E8C404", "01") + "00",
                BattlesimPacket.skillBarRecords(BAR, bar.set(80013309, 0)));
        assertBytes("7809" + "8B000000" + record("01E8C404", "00") + "00",
                BattlesimPacket.skillBarRecords(BAR, bar.set(BattlesimFloorEffects.HARDSHIP, 0)));
        bar.set(80013308, BattlesimPacket.SHOWN);
        bar.set(BattlesimFloorEffects.HARDSHIP, 2);
        assertBytes("78098B0000000100E5E7C404010000000000000000000000000000000000000000000000000000000000000000000000"
                        + "00000000000000000000000000000100FCE7C40401000000000000000000000000000000000000000000000000000000"
                        + "00000000000000000000000000000000000000000000010001E8C4040200000000000000000000000000000000000000"
                        + "00000000000000000000000000000000000000000000000000000000000000",
                BattlesimPacket.skillBarRecords(BAR, bar.set(80013285, BattlesimPacket.SHOWN)));
        assertBytes("7809" + "8B000000" + record("E5E7C404", "01") + record("FCE7C404", "00")
                        + record("01E8C404", "02") + "00",
                BattlesimPacket.skillBarRecords(BAR, bar.set(80013308, 0)));
    }
}
