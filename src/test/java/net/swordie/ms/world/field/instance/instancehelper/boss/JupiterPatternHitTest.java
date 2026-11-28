package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.handlers.boss.FirstAdversaryHandler;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * Jupiter's pattern hits, as on GMS (Mob.wz BossFieldSetInfo bossLuppiter): while the Balance gauge is 1 / 2 every hit
 * adds 5 / 10 Disruption and 2 / 5 to win back; while Balanced, Balance Jupiter's green attacks lower Magic Deflection
 * and its purple ones raise it, and the merge's end turns |Magic Deflection| into -40 / +30 / +60 Disruption.
 */
public class JupiterPatternHitTest {

    private static final int CHAR_ID = 0x00CB60E8;
    private static final int SPLIT = 0, BALANCED = 2, RUINOUS = 3;
    /** Jupiter's split attack 1095/0 and Balance Jupiter's attacks (category 1103, Hard keys carry +1000). */
    private static final int JUPITER_SWING = 109500000;
    private static final int PURPLE_COMBO = 110300004;
    private static final int GREEN_SLUMP = 110300007;
    private static final int CUTTING_SHOT = 110300005;
    private static final int CUTTING_SHOT_HARD = 110301005;
    private static final int LIMBO_LEGS = 101100002;
    /** The client's pattern hit report: 0, key 110300004, sub-skill 1, attack index 0. */
    private static final String PURPLE_COMBO_SUB1_REPORT = "00000000640B93060100000000000000";
    private static final File FIELD_SET_INFO = new File("bin/test-wz/Mob.wz/BossPattern/BossFieldSetInfo.img.xml");

    private Char chr;
    private Instance instance;
    private Field field;
    private JupiterInstanceHelper helper;
    private FieldSetContext ctx;

    @Before
    public void setUp() throws Exception {
        chr = spy(MockUtil.createChar());
        chr.setId(CHAR_ID);
        field = mock(Field.class);
        doReturn(field).when(chr).getField();
        when(field.getChars()).thenReturn(List.of(chr));
        instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.JUPITER_MODE_KEY)).thenReturn(0);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new JupiterInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
        set("started", true);
        ctx = (FieldSetContext) get("ctx");
    }

    private void set(String name, Object value) throws Exception {
        java.lang.reflect.Field f = JupiterInstanceHelper.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(helper, value);
    }

    private Object get(String name) throws Exception {
        java.lang.reflect.Field f = JupiterInstanceHelper.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(helper);
    }

    private int disruption() {
        return ctx.get(chr, "DeathCount");
    }

    private int bias() {
        return ctx.get(chr, "BiasLv");
    }

    @Test
    public void hitsAddNoDisruptionWhileTheBalanceGaugeIsEmpty() {
        helper.onPatternAttackHit(chr, JUPITER_SWING, -1);
        assertEquals(0, disruption());
        assertEquals(0, ctx.get(chr, "RollBackDeathCount"));
    }

    @Test
    public void everyHitAddsDisruptionByTheBalanceGauge() {
        ctx.set("BalanceGauge", 1);
        helper.onPatternAttackHit(chr, JUPITER_SWING, -1);
        helper.onPatternAttackHit(chr, JUPITER_SWING, -1);
        assertEquals(10, disruption());
        assertEquals(4, ctx.get(chr, "RollBackDeathCount"));
        ctx.set("BalanceGauge", 2);
        helper.onPatternAttackHit(chr, PURPLE_COMBO, 0);
        assertEquals(20, disruption());
        assertEquals(9, ctx.get(chr, "RollBackDeathCount"));
    }

    @Test
    public void anotherBossesPatternIsIgnored() {
        ctx.set("BalanceGauge", 2);
        helper.onPatternAttackHit(chr, LIMBO_LEGS, -1);
        assertEquals(0, disruption());
    }

    @Test
    public void balancedPurpleRaisesAndGreenLowersMagicDeflection() throws Exception {
        set("merged", BALANCED);
        helper.onPatternAttackHit(chr, PURPLE_COMBO, 1);
        helper.onPatternAttackHit(chr, PURPLE_COMBO, 2);
        assertEquals(2, bias());
        helper.onPatternAttackHit(chr, GREEN_SLUMP, 0);
        assertEquals(1, bias());
        helper.onPatternAttackHit(chr, GREEN_SLUMP, 1);
        assertEquals(1, bias());
    }

    @Test
    public void magicDeflectionMovesOnlyWhileBalanced() throws Exception {
        set("merged", SPLIT);
        helper.onPatternAttackHit(chr, PURPLE_COMBO, 1);
        set("merged", RUINOUS);
        helper.onPatternAttackHit(chr, PURPLE_COMBO, 1);
        assertEquals(0, bias());
    }

    @Test
    public void cuttingShotCountsOncePerRun() throws Exception {
        assumeTrue(PatternHotfixHandler.hasPatterns());
        set("merged", BALANCED);
        helper.onPatternAttackHit(chr, CUTTING_SHOT, -1);
        helper.onPatternAttackHit(chr, CUTTING_SHOT, -1);
        assertEquals(1, bias());
        PatternHotfixHandler.PatternInfo run = PatternHotfixHandler.pattern(CUTTING_SHOT_HARD);
        assertTrue(run != null && run.id() == CUTTING_SHOT_HARD);
        helper.onPatternStarting(mock(Mob.class), run);
        helper.onPatternAttackHit(chr, CUTTING_SHOT_HARD, -1);
        assertEquals(2, bias());
    }

    @Test
    public void aBalancedMergesEndSettlesMagicDeflection() throws Exception {
        assertSettles(1, 100, 60);
        assertSettles(-1, 100, 60);
        assertSettles(3, 100, 130);
        assertSettles(-2, 100, 130);
        assertSettles(-4, 100, 160);
        assertSettles(7, 100, 160);
        assertSettles(0, 20, 0);
    }

    @Test
    public void otherMergesLeaveDisruptionAlone() throws Exception {
        set("lastForm", RUINOUS);
        ctx.set(chr, "BiasLv", 5);
        settle();
        assertEquals(0, disruption());
    }

    @Test
    public void theClientsHitReportReachesJupiter() throws Exception {
        set("merged", BALANCED);
        ctx.set("BalanceGauge", 1);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        doReturn(instance).when(chr).getInstance();
        when(instance.getInstanceHelper()).thenReturn(helper);
        FirstAdversaryHandler.handlePatternAttackHit(client, new InPacket(bytes(PURPLE_COMBO_SUB1_REPORT)));
        assertEquals(5, disruption());
        assertEquals(1, bias());
    }

    /**
     * Every Magic Deflection hit in the data (bossLuppiter Event 5: pattern conditions feeding a BiasLv +1 / -1
     * handler; the boss-object damage tags are left out) moves it the same way here, and every pattern in the
     * helper's tables is one the data lists.
     */
    @Test
    public void theDeflectionTablesMatchTheData() throws Exception {
        assumeTrue(FIELD_SET_INFO.isFile());
        Element boss = child(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(FIELD_SET_INFO)
                .getDocumentElement(), "bossLuppiter");
        Element graph = child(child(boss, "Event"), "5");
        Element events = child(graph, "event"), handlers = child(graph, "handler");
        Method matches = JupiterInstanceHelper.class.getDeclaredMethod("matches", int[][].class, int.class,
                int.class, int.class);
        matches.setAccessible(true);
        Set<String> inData = new HashSet<>();
        int up = 0, down = 0;
        for (Element event : children(events)) {
            if (!"0".equals(value(child(event, "info"), "type"))) {
                continue;
            }
            Element handler = child(handlers, value(child(event, "connect"), "0"));
            Element info = child(handler, "info");
            assertEquals("BiasLv", value(info, "contextKey"));
            boolean raise = "1".equals(value(info, "calcOperatorType"));
            int[][] table = (int[][]) get(raise ? "DEFLECT_UP" : "DEFLECT_DOWN");
            int[][] other = (int[][]) get(raise ? "DEFLECT_DOWN" : "DEFLECT_UP");
            for (Element cg : children(child(child(event, "ConditionGroups"), "list"))) {
                Element c = child(cg, "conditionInfo");
                if (!"3".equals(value(c, "conditionType")) || value(c, "damageTag") != null) {
                    continue;
                }
                int cat = Integer.parseInt(value(c, "patternCategory"));
                int id = Integer.parseInt(value(c, "patternID"));
                String s = value(c, "patternSubSkillIndex");
                int sub = s == null ? -1 : Integer.parseInt(s);
                String what = cat + "/" + id + "/" + sub;
                assertTrue(what, (boolean) matches.invoke(null, table, cat, id, sub));
                assertFalse(what, sub >= 0 && (boolean) matches.invoke(null, other, cat, id, sub));
                inData.add(what);
                inData.add(cat + "/" + id + "/-1");
                if (raise) {
                    up++;
                } else {
                    down++;
                }
            }
        }
        assertEquals(9, up);
        assertEquals(5, down);
        for (String name : new String[]{"DEFLECT_UP", "DEFLECT_DOWN"}) {
            for (int[] t : (int[][]) get(name)) {
                assertTrue(name + " " + t[0] + "/" + t[1] + "/" + t[2],
                        inData.contains(t[0] + "/" + t[1] + "/" + t[2]));
            }
        }
    }

    private void assertSettles(int biasLv, int before, int after) throws Exception {
        set("lastForm", BALANCED);
        ctx.set(chr, "DeathCount", before);
        ctx.set(chr, "BiasLv", biasLv);
        settle();
        assertEquals("BiasLv " + biasLv, after, disruption());
        assertEquals(0, bias());
    }

    private void settle() throws Exception {
        Method m = JupiterInstanceHelper.class.getDeclaredMethod("settleDeflection");
        m.setAccessible(true);
        m.invoke(helper);
    }

    private static List<Element> children(Element e) {
        List<Element> out = new ArrayList<>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el) {
                out.add(el);
            }
        }
        return out;
    }

    private static Element child(Element e, String name) {
        for (Element c : children(e)) {
            if (name.equals(c.getAttribute("name"))) {
                return c;
            }
        }
        throw new AssertionError("no " + name + " under " + e.getAttribute("name"));
    }

    private static String value(Element e, String name) {
        for (Element c : children(e)) {
            if (name.equals(c.getAttribute("name"))) {
                return c.getAttribute("value");
            }
        }
        return null;
    }

    private static byte[] bytes(String hex) {
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
