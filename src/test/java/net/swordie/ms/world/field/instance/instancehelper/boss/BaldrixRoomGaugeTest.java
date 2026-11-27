package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.handlers.boss.FirstAdversaryHandler;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Baldrix's phase 1 Overflowing Magic as on GMS: a gauge per room, the player's room falling by 12 a second (Hard 10)
 * and the empty rooms rising by 8 from 3 s on, pattern hits adding their incGauge, and the 2-minute sweep cashing
 * each gauge into the Magic Erosion (which the client shows as the erosion so far).
 */
public class BaldrixRoomGaugeTest {

    private static final int NORMAL = 0;
    private static final int HARD = 1;
    /** GMS: the rooms 3.7 s into phase 1, Sleipnir's room at 8, the player in Baldrix's room. */
    private static final String GMS_ROOMS_8 = "940A 0E000000 03000000 9B010000 00000000 9C010000 08000000 9D010000"
            + " 00000000 00000000 00000000 00000000 00000000 00000000 03000000 9B010000 01000000 9C010000 00000000"
            + " 9D010000 00000000 01000000 00";
    /** GMS: the client's report of Baldrix's Glory (1042/1) hitting, then Blind Side's lightning (1041/1, sub 0). */
    private static final String GMS_GLORY_HIT = "00000000 41F73506 FFFFFFFF 00000000";
    private static final String GMS_LIGHTNING_HIT = "00000000 A1703406 00000000 00000000";
    /** GMS: the Magic Erosion after the first sweep (both empty rooms past 750), then after a solo death. */
    private static final String GMS_EROSION_140 = "940A 07000000 00 8C000000";
    private static final String GMS_EROSION_340 = "940A 07000000 00 54010000";

    private final List<OutPacket> broadcast = new CopyOnWriteArrayList<>();
    private final List<OutPacket> written = new CopyOnWriteArrayList<>();
    private Char chr;
    private Instance instance;
    private BaldrixInstanceHelper helper;

    @Before
    public void setUp() {
        chr = spy(MockUtil.createChar());
        Field field = mock(Field.class);
        when(field.getId()).thenReturn(BossConstants.BALDRIX_FIELDS[NORMAL][0]);
        doAnswer(inv -> broadcast.add(inv.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        doAnswer(inv -> written.add(inv.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(field).when(chr).getField();
        instance = mock(Instance.class);
        when(instance.getField(anyInt())).thenReturn(field);
        when(instance.getChars()).thenReturn(List.of(chr));
        helper = newHelper(NORMAL);
    }

    private BaldrixInstanceHelper newHelper(int mode) {
        when(instance.getProperty(BossConstants.BALDRIX_MODE_KEY)).thenReturn(mode);
        BaldrixInstanceHelper h = new BaldrixInstanceHelper();
        try {
            Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
            setInstance.setAccessible(true);
            setInstance.invoke(h, instance);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return h;
    }

    private void tickTo(BaldrixInstanceHelper h, long fromMs, long toMs) {
        for (long t = fromMs; t <= toMs; t += BaldrixInstanceHelper.ROOM_TICK_MS) {
            h.roomTick(t);
        }
    }

    @Test
    public void theRoomsStartAfterThreeSecondsAndEachChangeIsShown() {
        helper.startRooms(true, 0);
        assertEquals(1, broadcast.size()); // the empty rooms, not started
        tickTo(helper, 1000, 2000);
        assertEquals(1, broadcast.size());
        helper.roomTick(3000);
        // Baldrix's room stays at 0; Sleipnir's then the Ancient God's rise, each sent on its own
        assertEquals(3, broadcast.size());
        assertBytes(GMS_ROOMS_8, broadcast.get(1));
        assertEquals(8, helper.roomGauge(2));
        helper.roomTick(4000);
        assertEquals(16, helper.roomGauge(1));
        assertEquals(0, helper.roomGauge(BaldrixInstanceHelper.PLAYER_ROOM));
    }

    @Test
    public void hitsFillThePlayersRoomAndItFallsByTwelveOrTenOnHard() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.startRooms(true, 0);
        hit(helper, GMS_GLORY_HIT);
        assertEquals(140, helper.roomGauge(0));
        hit(helper, GMS_LIGHTNING_HIT); // the sub attack's own 60, not Blind Side's 130
        assertEquals(200, helper.roomGauge(0));
        helper.roomTick(3000);
        assertEquals(188, helper.roomGauge(0));

        BaldrixInstanceHelper hard = newHelper(HARD);
        hard.startRooms(true, 0);
        hit(hard, GMS_GLORY_HIT); // a Normal key: still its Normal value, the client sends the key of its own run
        hard.roomTick(3000);
        assertEquals(130, hard.roomGauge(0));
    }

    @Test
    public void otherPhasesAndOtherBossesAddNothing() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.startRooms(false, 0);
        hit(helper, GMS_GLORY_HIT);
        assertEquals(0, helper.roomGauge(0));
        helper.startRooms(true, 0);
        helper.onPatternAttackHit(chr, 101100002, -1); // Limbo's legs
        helper.onPatternAttackHit(chr, 106000001, -1); // phase 3's Godslayer Baldrix
        assertEquals(0, helper.roomGauge(0));
    }

    @Test
    public void theSweepCashesEachRoomIntoTheErosionAndEmptiesThem() {
        helper.startRooms(true, 0);
        tickTo(helper, 1000, BaldrixInstanceHelper.SWEEP_MS - 1000);
        assertEquals(936, helper.roomGauge(1));
        assertEquals(936, helper.roomGauge(2));
        written.clear();
        helper.roomTick(BaldrixInstanceHelper.SWEEP_MS);
        assertEquals(0, helper.roomGauge(1));
        assertEquals(0, helper.roomGauge(2));
        assertEquals(1, written.size());
        assertBytes(GMS_EROSION_140, written.get(0));
        // the rooms rest for 3 s, then move again
        helper.roomTick(BaldrixInstanceHelper.SWEEP_MS + 2000);
        assertEquals(0, helper.roomGauge(1));
        helper.roomTick(BaldrixInstanceHelper.SWEEP_MS + 3000);
        assertEquals(8, helper.roomGauge(1));
        // a solo death adds its 200 on top
        helper.addSharedGauge(200);
        assertBytes(GMS_EROSION_340, written.get(1));
    }

    @Test
    public void eachLineAddsItsErosion() {
        int[][] cases = {{0, 0}, {249, 0}, {250, 20}, {499, 20}, {500, 50}, {750, 70}, {999, 70}, {1000, 90}};
        for (int[] c : cases) {
            assertEquals("gauge " + c[0], c[1], BaldrixInstanceHelper.sweepErosion(c[0]));
        }
    }

    @Test
    public void everyPhaseOnePatternWithAGaugeRiseIsTaken() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        int counted = 0;
        for (int category = 1041; category <= 1053; category++) {
            for (int difficulty = 0; difficulty <= 1; difficulty++) {
                for (PatternHotfixHandler.PatternInfo p : PatternHotfixHandler.patterns(category, difficulty)) {
                    int rise = p.skill("incGauge");
                    if (rise <= 0) {
                        continue;
                    }
                    BaldrixInstanceHelper h = newHelper(NORMAL);
                    h.startRooms(true, 0);
                    h.onPatternAttackHit(chr, p.id(), -1);
                    assertEquals("pattern " + p.id(), Math.min(BaldrixInstanceHelper.ROOM_GAUGE_MAX, rise),
                            h.roomGauge(0));
                    counted++;
                }
            }
        }
        // PatternSystem.img: 1041/0-2,5, 1042/0-1, 1043/0-2, 1044/0,2-3, 1045/0-3, 1046-1049/0, 1050/1-3: 23 per difficulty
        assertEquals(2 * 23, counted);
    }

    private void hit(BaldrixInstanceHelper h, String hex) {
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        doReturn(instance).when(chr).getInstance();
        when(instance.getInstanceHelper()).thenReturn(h);
        FirstAdversaryHandler.handlePatternAttackHit(client, new InPacket(bytes(hex)));
    }

    private static byte[] bytes(String hex) {
        String h = hex.replace(" ", "");
        byte[] out = new byte[h.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(h.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
