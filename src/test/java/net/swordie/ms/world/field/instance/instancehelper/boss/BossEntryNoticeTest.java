package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The fight notices GMS shows that come from the boss helpers: the grey line on entering a fight map (First
 * Adversary, Kai, Baldrix) and Baldrix's phase 1 pattern lines from the data.
 */
public class BossEntryNoticeTest {

    /** Baldrix's Normal phase 1 pattern 1041/003: a chat line and a weather notice. */
    private static final int BALDRIX_WEAKNESS_NORMAL = 104100003;
    /** Baldrix's Normal phase 1 pattern 1041/005: a chat line only. */
    private static final int BALDRIX_REVERB_NORMAL = 104100005;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();

    @Test
    public void firstAdversaryPhaseOneHasTheEnduringWillLine() {
        FirstAdversaryInstanceHelper helper = new FirstAdversaryInstanceHelper();
        assertEquals(410020100, helper.stages()[0].fieldId());
        assertEquals("Use Enduring Will to negate attacks from the First Adversary for a short time. Successfully"
                + " doing so empowers your Godsphere, increasing the Power of Order.", helper.entryLine(0));
        assertNull(helper.entryLine(1));
        assertNull(helper.entryLine(2));
    }

    @Test
    public void kaiHasTheChronoGaugeLine() {
        KaiInstanceHelper helper = new KaiInstanceHelper();
        assertEquals(993277600, helper.stages()[0].fieldId());
        assertEquals("Your Chrono Gauge charges over time, but taking damage from Kai's attacks will drain it!",
                helper.entryLine(0));
    }

    @Test
    public void baldrixPhaseOneHasTheStrongSideLine() {
        BaldrixInstanceHelper helper = new BaldrixInstanceHelper();
        assertEquals(410014100, helper.stages()[0].fieldId());
        assertEquals("Attacks dealt to Baldrix's strong side deal reduced Final Damage.", helper.entryLine(0));
        assertNull(helper.entryLine(1));
        assertNull(helper.entryLine(2));
    }

    @Test
    public void enteringTheMapShowsTheLineOnceAndOnlyThere() {
        BaldrixInstanceHelper helper = new BaldrixInstanceHelper();
        Char chr = mock(Char.class);
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(chr).write(any(OutPacket.class));
        Field waiting = field(410031300);
        Field fight = field(410014100);
        Field phaseTwo = field(helper.stages()[1].fieldId());
        helper.onWarp(chr, waiting, fight);
        List<OutPacket> lines = systemLines();
        assertEquals(1, lines.size());
        assertTrue(PacketBytes.hex(lines.get(0)).replace(" ", "")
                .endsWith(hex(BaldrixInstanceHelper.STRONG_SIDE_LINE)));
        sent.clear();
        helper.onWarp(chr, fight, fight); // a revive in the same map
        helper.onWarp(chr, fight, phaseTwo);
        assertEquals(0, systemLines().size());
    }

    @Test
    public void baldrixPatternsShowTheirDataLineThenTheNotice() throws Exception {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        BaldrixInstanceHelper helper = withInstance(new BaldrixInstanceHelper());
        helper.onPatternStarting(mock(Mob.class), pattern(BALDRIX_WEAKNESS_NORMAL));
        assertEquals(2, sent.size());
        assertEquals(OutHeader.MESSAGE.getValue(), sent.get(0).getHeader());
        assertTrue(PacketBytes.hex(sent.get(0)).replace(" ", "").endsWith(
                hex("If you're not close enough to Baldrix, the concentrated magic will hide Baldrix's weakness.")));
        assertEquals(OutHeader.WEATHER_EFFECT_NOTICE.getValue(), sent.get(1).getHeader());
        // as on GMS: the text, type 445, 2500 ms, forced
        String text = "You'll have to do better than that to broach my defenses.";
        assertEquals(String.format("%02X00", text.length()) + hex(text) + "BD010000C409000001",
                PacketBytes.hex(sent.get(1)).replace(" ", "").substring(4));
        sent.clear();
        helper.onPatternStarting(mock(Mob.class), pattern(BALDRIX_REVERB_NORMAL));
        assertEquals(1, sent.size());
        assertEquals(OutHeader.MESSAGE.getValue(), sent.get(0).getHeader());
    }

    /** Every phase 1 pattern with a message shows it, and the others show nothing (Normal and Hard). */
    @Test
    public void everyBaldrixPhaseOneMessageIsShown() throws Exception {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        BaldrixInstanceHelper helper = withInstance(new BaldrixInstanceHelper());
        int shown = 0;
        for (int category = 1041; category <= 1053; category++) {
            for (int difficulty = 0; difficulty <= 1; difficulty++) {
                for (PatternHotfixHandler.PatternInfo p : PatternHotfixHandler.patterns(category, difficulty)) {
                    sent.clear();
                    helper.onPatternStarting(mock(Mob.class), p);
                    int expected = p.message() == null ? 0 : (notEmpty(p.message().system()) ? 1 : 0)
                            + (notEmpty(p.message().weather()) ? 1 : 0);
                    assertEquals("pattern " + p.id(), expected, sent.size());
                    shown += expected > 0 ? 1 : 0;
                }
            }
        }
        // PatternSystem.img: 1041/3, 1041/5, 1043/1, 1044/0, 1045/2, 1045/4, 1050/0, 1050/3 on Normal and on Hard
        assertEquals(16, shown);
    }

    @Test
    public void baldrixOpeningWarningShowsTheLineThenTheNotice() throws Exception {
        BaldrixInstanceHelper helper = withInstance(new BaldrixInstanceHelper());
        helper.magicRiseWarning();
        assertEquals(2, sent.size());
        assertEquals(OutHeader.MESSAGE.getValue(), sent.get(0).getHeader());
        assertTrue(PacketBytes.hex(sent.get(0)).replace(" ", "").endsWith(hex("Baldrix's magic will slowly"
                + " increase. If it reaches a certain point, all party members will be at risk.")));
        // as on GMS: the text (with its trailing space), type 445, 2500 ms, forced
        String text = "Soon I will control even here. Try as you might to resist. ";
        assertEquals(String.format("%02X00", text.length()) + hex(text) + "BD010000C409000001",
                PacketBytes.hex(sent.get(1)).replace(" ", "").substring(4));
    }

    @Test
    public void limboPhaseOneTurnWarningShowsTheLineThenTheNotice() throws Exception {
        LimboInstanceHelper helper = withInstance(new LimboInstanceHelper());
        helper.turnWarning(0);
        assertEquals(2, sent.size());
        assertEquals(OutHeader.MESSAGE.getValue(), sent.get(0).getHeader());
        assertTrue(PacketBytes.hex(sent.get(0)).replace(" ", "").endsWith(hex("The space will transform soon"
                + " transform. If you don't use enough cleansing energy, your erosion will worsen.")));
        // as on GMS: the text, type 423, 2500 ms, forced
        String text = "Squirm all you want, but there is no escape!";
        assertEquals(String.format("%02X00", text.length()) + hex(text) + "A7010000C409000001",
                PacketBytes.hex(sent.get(1)).replace(" ", "").substring(4));
        sent.clear();
        helper.turnWarning(1); // not the current stage
        assertEquals(0, sent.size());
    }

    private <T extends InstanceHelper> T withInstance(T helper) throws Exception {
        Instance instance = mock(Instance.class);
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(instance).broadcast(any(OutPacket.class));
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
        return helper;
    }

    private List<OutPacket> systemLines() {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.MESSAGE.getValue()).toList();
    }

    private static Field field(int id) {
        Field f = mock(Field.class);
        when(f.getId()).thenReturn(id);
        return f;
    }

    private static boolean notEmpty(String s) {
        return s != null && !s.isEmpty();
    }

    private static PatternHotfixHandler.PatternInfo pattern(int id) {
        PatternHotfixHandler.PatternInfo p = PatternHotfixHandler.pattern(id);
        assertNotNull("pattern " + id, p);
        return p;
    }

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
