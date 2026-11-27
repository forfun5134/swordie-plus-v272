package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.field.LimboFieldPacket;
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
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * A Limbo pattern hit adds the pattern's incFailGauge to the player's Erosion, as on GMS: Specter A's legs
 * (1011/2) and Specter B's legs (1013/0) added 10 each on Normal, Specter A's other attacks nothing.
 */
public class LimboPatternHitErosionTest {

    private static final int NORMAL = 0;
    private static final int CHAR_ID = 0x00CB60E8;
    private static final int LEGS_A_NORMAL = 101100002;
    private static final int LEGS_B_NORMAL = 101300000;
    private static final int LEGS_A_HARD = 101101002;
    private static final int SWING_A_NORMAL = 101000001;
    private static final int EYE_A_NORMAL = 101100001;
    /** Another boss's pattern key (First Adversary). */
    private static final int OTHER_BOSS = 103500001;
    private static final int LEGS_NORMAL_EROSION = 10;
    private static final int LEGS_HARD_EROSION = 15;
    /** The client's report of Specter A's legs hitting (pattern key 101100002). */
    private static final String GMS_LEGS_HIT_REPORT = "00000000E2A90606FFFFFFFF00000000";

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Char chr;
    private Instance instance;
    private LimboInstanceHelper helper;

    @Before
    public void setUp() throws Exception {
        chr = spy(MockUtil.createChar());
        chr.setId(CHAR_ID);
        Field field = mock(Field.class);
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        doReturn(field).when(chr).getField();
        instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.LIMBO_MODE_KEY)).thenReturn(NORMAL);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = newHelper();
    }

    private LimboInstanceHelper newHelper() throws Exception {
        LimboInstanceHelper h = new LimboInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(h, instance);
        return h;
    }

    @Test
    public void legsAddTheirErosionAndOtherAttacksNone() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.onPatternAttackHit(chr, SWING_A_NORMAL);
        helper.onPatternAttackHit(chr, EYE_A_NORMAL);
        helper.onPatternAttackHit(chr, OTHER_BOSS);
        assertEquals(0, sent.size());
        helper.onPatternAttackHit(chr, LEGS_A_NORMAL);
        assertErosion(LEGS_NORMAL_EROSION, sent.get(0));
        helper.onPatternAttackHit(chr, LEGS_B_NORMAL);
        assertErosion(2 * LEGS_NORMAL_EROSION, sent.get(1));
        assertEquals(2, sent.size());
    }

    @Test
    public void hardLegsUseTheHardValue() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.onPatternAttackHit(chr, LEGS_A_HARD);
        assertEquals(1, sent.size());
        assertErosion(LEGS_HARD_EROSION, sent.get(0));
    }

    @Test
    public void theClientsHitReportReachesTheHelper() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        doReturn(instance).when(chr).getInstance();
        when(instance.getInstanceHelper()).thenReturn(helper);
        FirstAdversaryHandler.handlePatternAttackHit(client, new InPacket(bytes(GMS_LEGS_HIT_REPORT)));
        assertEquals(1, sent.size());
        assertErosion(LEGS_NORMAL_EROSION, sent.get(0));
    }

    /** Every Limbo pattern with an incFailGauge in the data is one the helper takes, on both difficulties. */
    @Test
    public void everyLimboPatternWithErosionIsTaken() throws Exception {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        int counted = 0;
        for (int category = 1010; category <= 1035; category++) {
            for (int difficulty = 0; difficulty <= 1; difficulty++) {
                for (PatternHotfixHandler.PatternInfo p : PatternHotfixHandler.patterns(category, difficulty)) {
                    int erosion = p.skill("incFailGauge");
                    if (erosion <= 0) {
                        continue;
                    }
                    sent.clear();
                    newHelper().onPatternAttackHit(chr, p.id());
                    assertEquals("pattern " + p.id(), 1, sent.size());
                    assertErosion(erosion, sent.get(0));
                    counted++;
                }
            }
        }
        // PatternSystem.img: 13 Normal (1011/2, 1013/0, 1015/0, 1019/0-1, 1021/0, 1021/3, 1022/1-2, 1023/2, 1024/0,
        // 1029/1, 1035/3) and 17 Hard (the same plus 1017/0, 1026/0, 1029/0, 1032/0)
        assertEquals(30, counted);
    }

    private static void assertErosion(int value, OutPacket packet) {
        assertEquals(LimboFieldPacket.erosionList(0, Map.of()).getHeader(), packet.getHeader());
        String tail = String.format("01000000E860CB00%02X000000", value);
        assertTrue(PacketBytes.hex(packet), PacketBytes.hex(packet).replace(" ", "").endsWith(tail));
    }

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
