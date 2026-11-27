package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A Limbo pattern with a SkillData/message shows it as GMS does when the pattern starts: Specter A's Abyss Watcher
 * (1011/0) the chat line and the weather notice, Limbo's platform interference (1013/2) the chat line only.
 */
public class LimboPatternMessageTest {

    private static final int NORMAL = 0;
    private static final int ABYSS_WATCHER_NORMAL = 101100000;
    private static final int PLATFORMS_NORMAL = 101300002;
    private static final int SWING_A_NORMAL = 101000001;
    private static final String ABYSS_WATCHER_LINE =
            "The abyssal being opens its eyes at certain times and pulls in moving beings.";
    private static final String PLATFORMS_LINE = "Limbo interferes in the replicated space to removes blockers.";
    /** GMS's weather notice: the text, type 423, 1500 ms, forced. */
    private static final String GMS_WATCHER_NOTICE = "2200" + hex("The abyssal being is watching you.")
            + "A7010000DC05000001";

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private LimboInstanceHelper helper;

    @Before
    public void setUp() throws Exception {
        Field field = mock(Field.class);
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(field).broadcastPacket(any(OutPacket.class));
        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.LIMBO_MODE_KEY)).thenReturn(NORMAL);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new LimboInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
    }

    @Test
    public void theAbyssWatcherShowsTheLineThenTheNotice() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.onPatternStarting(mock(Mob.class), pattern(ABYSS_WATCHER_NORMAL));
        assertEquals(2, sent.size());
        assertSystemLine(ABYSS_WATCHER_LINE, sent.get(0));
        assertEquals(OutHeader.WEATHER_EFFECT_NOTICE.getValue(), sent.get(1).getHeader());
        // the body after the 2-byte opcode
        assertEquals(GMS_WATCHER_NOTICE, PacketBytes.hex(sent.get(1)).replace(" ", "").substring(4));
    }

    @Test
    public void thePlatformInterferenceShowsOnlyTheLine() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.onPatternStarting(mock(Mob.class), pattern(PLATFORMS_NORMAL));
        assertEquals(1, sent.size());
        assertSystemLine(PLATFORMS_LINE, sent.get(0));
    }

    @Test
    public void aPatternWithoutAMessageShowsNothing() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        helper.onPatternStarting(mock(Mob.class), pattern(SWING_A_NORMAL));
        assertEquals(0, sent.size());
    }

    /** Every Limbo pattern with a message in the data shows something, on both difficulties. */
    @Test
    public void everyLimboPatternMessageIsShown() {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        int counted = 0;
        for (int category = 1010; category <= 1035; category++) {
            for (int difficulty = 0; difficulty <= 1; difficulty++) {
                for (PatternHotfixHandler.PatternInfo p : PatternHotfixHandler.patterns(category, difficulty)) {
                    if (p.message() == null) {
                        continue;
                    }
                    sent.clear();
                    helper.onPatternStarting(mock(Mob.class), p);
                    int expected = (p.message().system() != null ? 1 : 0) + (p.message().weather() != null ? 1 : 0);
                    assertEquals("pattern " + p.id(), expected, sent.size());
                    assertTrue("pattern " + p.id(), expected > 0);
                    counted++;
                }
            }
        }
        // PatternSystem.img: 1011/0, 1013/2, 1019/0-1, 1021/1, 1029/1 on Normal and on Hard
        assertEquals(12, counted);
    }

    private static PatternHotfixHandler.PatternInfo pattern(int id) {
        PatternHotfixHandler.PatternInfo p = PatternHotfixHandler.pattern(id);
        assertNotNull("pattern " + id, p);
        return p;
    }

    private static void assertSystemLine(String text, OutPacket packet) {
        assertEquals(OutHeader.MESSAGE.getValue(), packet.getHeader());
        assertTrue(PacketBytes.hex(packet), PacketBytes.hex(packet).replace(" ", "").endsWith(hex(text)));
    }

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
