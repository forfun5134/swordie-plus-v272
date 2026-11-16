package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Lotus's barrier and the Kaling Perils' white shields drain by damage over the boss's HP gauge layers, as GMS does:
 * Normal Lotus (225 layers) shows 94, 92, 84 after 148,289,808, 207,217,657 and 388,641,723 damage of a 10,500,000
 * gauge, and Hard Lotus (4,755 layers) 74 after 13,153,192,729.
 */
public class ShieldGaugesTest {

    private static final int LOTUS_NORMAL = 8881100, LOTUS_HARD = 8881150, QIONGQI = 8880900;
    private static final int OID = 0x00123456;
    private static final String OID_HEX = "56341200";
    private static final long BARRIER = 10_500_000;
    private static final String BARRIER_HEX = "A037A00000000000";
    private static final int KNIGHTS_HP = 8880505;
    private static final long KNIGHT_GAUGE = 25_000_000;
    private static final String KNIGHT_GAUGE_HEX = "40787D0100000000";

    private static Mob mob(int templateId, Field field) {
        Mob mob = new Mob(templateId);
        mob.setObjectId(OID);
        mob.setField(field);
        return mob;
    }

    private static List<String> sent(Field field) {
        ArgumentCaptor<OutPacket> out = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, atLeast(0)).broadcastPacket(out.capture());
        return out.getAllValues().stream().map(p -> PacketBytes.hex(p).replace(" ", "")).collect(Collectors.toList());
    }

    private static String gauge(int percent, String max) {
        return "2A07" + OID_HEX + String.format("%02X000000", percent) + max;
    }

    @Test
    public void lotusBarrierHoldsItsGaugeTimesTheLayers() {
        Assert.assertEquals(BARRIER * 225, ShieldGauges.capacity(new Mob(LOTUS_NORMAL), BARRIER));
        Assert.assertEquals(BARRIER * 4755, ShieldGauges.capacity(new Mob(LOTUS_HARD), BARRIER));
        Assert.assertEquals(21_000_000L * 46_000, ShieldGauges.capacity(new Mob(QIONGQI), 21_000_000));
    }

    @Test
    public void lotusNormalDrainsAsOnGms() {
        Field field = mock(Field.class);
        Mob lotus = mob(LOTUS_NORMAL, field);
        ShieldGauges gauges = new ShieldGauges();
        ShieldGauges.Shield shield = gauges.raise(lotus, BARRIER, Map.of(MobStat.ShieldGauge, new Option()),
                MobStat.PatternBarrier, ShieldGauges.Style.BARRIER);
        Assert.assertNotNull(shield);
        Assert.assertEquals(148_289_808, gauges.absorb(lotus, 148_289_808));
        gauges.absorb(lotus, 58_927_849);
        gauges.absorb(lotus, 181_424_066);
        long left = BARRIER * 225 - 388_641_723;
        Assert.assertEquals(left, gauges.absorb(lotus, 15_220_009_183L));
        Assert.assertEquals(0, gauges.absorb(lotus, 15_355_710_651L));
        List<String> out = sent(field);
        Assert.assertEquals(gauge(100, BARRIER_HEX), out.get(1));
        Assert.assertEquals(gauge(94, BARRIER_HEX), out.get(2));
        Assert.assertEquals(gauge(92, BARRIER_HEX), out.get(3));
        Assert.assertEquals(gauge(84, BARRIER_HEX), out.get(4));
        Assert.assertTrue(out.get(5), out.get(5).startsWith("DA06" + OID_HEX));
        Assert.assertEquals(gauge(0, BARRIER_HEX), out.get(6));
        Assert.assertTrue(out.get(7), out.get(7).startsWith("DA06" + OID_HEX));
        Assert.assertEquals(gauge(0, BARRIER_HEX), out.get(8));
        gauges.expire(lotus, shield);
        Assert.assertEquals(9, sent(field).size());
    }

    @Test
    public void lotusBarrierThatRunsOutDropsTheMax() {
        Field field = mock(Field.class);
        Mob lotus = mob(LOTUS_HARD, field);
        ShieldGauges gauges = new ShieldGauges();
        ShieldGauges.Shield shield = gauges.raise(lotus, BARRIER, Map.of(MobStat.ShieldGauge, new Option()),
                MobStat.PatternBarrier, ShieldGauges.Style.BARRIER);
        gauges.absorb(lotus, 13_153_192_729L);
        gauges.expire(lotus, shield);
        List<String> out = sent(field);
        Assert.assertEquals(gauge(74, BARRIER_HEX), out.get(2));
        Assert.assertTrue(out.get(3), out.get(3).startsWith("DA06" + OID_HEX));
        Assert.assertEquals(gauge(0, "0000000000000000"), out.get(4));
        Assert.assertFalse(gauges.has(lotus));
    }

    @Test
    public void kalingShieldEndsWithTheGaugeThenTheReset() {
        Field field = mock(Field.class);
        Mob peril = mob(QIONGQI, field);
        ShieldGauges gauges = new ShieldGauges();
        ShieldGauges.Shield shield = gauges.raise(peril, 21_000_000, Map.of(MobStat.ShieldGauge, new Option()),
                MobStat.ShieldGauge, ShieldGauges.Style.CURRENT);
        gauges.absorb(peril, 21_000_000L * 46_000);
        gauges.absorb(peril, 1_000);
        gauges.expire(peril, shield);
        List<String> out = sent(field);
        String max = "406F400100000000";
        Assert.assertEquals(gauge(0, max), out.get(2));
        Assert.assertEquals(gauge(0, max), out.get(3));
        Assert.assertEquals(gauge(0, max), out.get(4));
        Assert.assertTrue(out.get(5), out.get(5).startsWith("DA06" + OID_HEX));
        Assert.assertEquals(6, out.size());
    }

    @Test
    public void droppedShieldTakesNoMoreDamageAndSendsNothing() {
        Field field = mock(Field.class);
        Mob holder = mob(KNIGHTS_HP, field);
        ShieldGauges gauges = new ShieldGauges();
        gauges.raise(holder, KNIGHT_GAUGE, Map.of(MobStat.ShieldGauge, new Option()), MobStat.ShieldGauge,
                ShieldGauges.Style.CURRENT);
        long capacity = ShieldGauges.capacity(holder, KNIGHT_GAUGE);
        Assert.assertEquals(capacity / 2, gauges.absorb(holder, capacity / 2));
        Assert.assertEquals(capacity - capacity / 2, gauges.left(holder));
        Assert.assertEquals(capacity - capacity / 2, gauges.absorb(holder, capacity));
        Assert.assertEquals(0, gauges.left(holder));
        gauges.drop(holder);
        Assert.assertFalse(gauges.has(holder));
        Assert.assertEquals(0, gauges.absorb(holder, capacity));
        List<String> out = sent(field);
        Assert.assertEquals(gauge(50, KNIGHT_GAUGE_HEX), out.get(2));
        Assert.assertEquals(gauge(0, KNIGHT_GAUGE_HEX), out.get(3));
        Assert.assertEquals(4, out.size());
    }
}
