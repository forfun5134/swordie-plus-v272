package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The Operation Ultima Shadow Supplies (window 1804): the HUD's toggle (103125:canFever), the drop count
 * (103113:feverCnt) and the 0..500 gauge (103113:mobCnt).
 */
public class ShadowSuppliesTest {

    private static final int WINDOW = ShadowSupplies.WINDOW;
    private static final int SUPPLY = ShadowSupplies.SUPPLY_RECORD;
    private static final int SKILL = ShadowSupplies.SKILL_RECORD;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    private Field field;

    @Before
    public void setUp() {
        // inside Event List tab 4, row 5's own period (202611110000..202612152359)
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-26T20:00:00Z"), ZoneOffset.UTC));
        field = mock(Field.class);
    }

    @After
    public void tearDown() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        questData.close();
    }

    private Char player() {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.getAvatarData().getCharacterStat().setName("Ultima");
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new java.util.HashSet<>());
        // the Shadow Supplies entry shows for characters that finished the story quest
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        chr.setField(field);
        ShadowSupplies.sync(chr);
        return chr;
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static String text(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private void kill(Char chr, int count) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn((int) chr.getLevel());
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);
        for (int i = 0; i < count; i++) {
            ShadowSupplies.onMobKilled(mob);
        }
    }

    // ---------------------------------------------------------------------------------------------------- the toggle

    @Test
    public void aFreshRecordStartsFullAndOn() {
        Char chr = player();

        assertEquals(ShadowSupplies.MAX_SUPPLIES, ShadowSupplies.supplies(chr));
        assertEquals(0, ShadowSupplies.gauge(chr));
        assertTrue(ShadowSupplies.enabled(chr));
    }

    @Test
    public void theTwoButtonsMoveCanFeverAndSendGmsOwnLine() {
        Char chr = player();

        // button:on (1301) is drawn while canFever is 1: the click turns supplies off
        ShadowSupplies.onButton(chr, WINDOW, ShadowSupplies.BUTTON_ON);

        assertFalse(ShadowSupplies.enabled(chr));
        assertEquals("0", text(chr, SKILL, "canFever"));

        // button:off (1302) turns them back on
        ShadowSupplies.onButton(chr, WINDOW, ShadowSupplies.BUTTON_OFF);

        assertTrue(ShadowSupplies.enabled(chr));
        assertEquals("1", text(chr, SKILL, "canFever"));
    }

    @Test
    public void theToggleLineIsGmsTypeElevenMessage() {
        Char chr = player();
        ShadowSupplies.onButton(chr, WINDOW, ShadowSupplies.BUTTON_ON);

        // GMS's write: type 11, u16 length 44, the line
        assertBytes("B500 0B 2C00 54686520536861646F7720537570706C69657320736B696C6C20686173206265656E2064697361626C65642E",
                WvsContext.message(MessagePacket.systemMessage(ShadowSupplies.DISABLED_LINE)));
    }

    @Test
    public void theToggleReachesTheClientAsThe103125Record() {
        Char chr = player();
        ShadowSupplies.onButton(chr, WINDOW, ShadowSupplies.BUTTON_ON);

        Quest skill = chr.getQuestManager().getQuestById(SKILL);
        // 103125, then "canFever=0": GMS's write, beside the type-11 line
        assertBytes("B500 0D D5920100 0A00 63616E46657665723D30",
                WvsContext.message(MessagePacket.questRecordExMessage(skill)));
    }

    // ----------------------------------------------------------------------------------------------------- the gauge

    @Test
    public void everyNearLevelKillFillsTheGaugeWhileTheSkillIsOn() {
        Char chr = player();

        kill(chr, 3);

        assertEquals(3, ShadowSupplies.gauge(chr));
        assertEquals(ShadowSupplies.MAX_SUPPLIES, ShadowSupplies.supplies(chr));
    }

    @Test
    public void aFullGaugeSpendsOneSupplyAndStartsTheNext() {
        Char chr = player();
        set(chr, SUPPLY, "feverCnt", "49");
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 1));

        kill(chr, 1);
        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL);

        // GMS: feverCnt 49 -> 48 when the client answers the gauge-full effect, then mobCnt 0
        assertEquals(48, ShadowSupplies.supplies(chr));
        assertEquals(0, ShadowSupplies.gauge(chr));
    }

    @Test
    public void aFullGaugeMarksItselfAndSummonsTheBox() {
        Char chr = player();
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 1));

        kill(chr, 1);

        // GMS's write: FL=0 while mobCnt is still 500
        assertEquals("0", text(chr, SUPPLY, "FL"));
        assertTrue(chr.getSession().has(ShadowSupplies.boxUpKey()));
    }

    @Test
    public void theBoxWaitsForTheClientsAnswerToTheEffect() {
        Char chr = player();
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 1));

        kill(chr, 1);
        // the effect is playing: no supply spent yet, the gauge still full
        assertEquals(ShadowSupplies.MAX_SUPPLIES, ShadowSupplies.supplies(chr));
        assertEquals(ShadowSupplies.GAUGE, ShadowSupplies.gauge(chr));

        ShadowSupplies.onSkillStartRequest(chr, 80004040); // another skill's answer does nothing
        assertEquals(ShadowSupplies.MAX_SUPPLIES, ShadowSupplies.supplies(chr));

        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL);
        assertEquals(ShadowSupplies.MAX_SUPPLIES - 1, ShadowSupplies.supplies(chr));
        assertEquals(0, ShadowSupplies.gauge(chr));

        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL); // a repeat spends nothing more
        assertEquals(ShadowSupplies.MAX_SUPPLIES - 1, ShadowSupplies.supplies(chr));
    }

    @Test
    public void killsDoNotFillTheGaugeWhileTheBoxIsUp() {
        Char chr = player();
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 1));

        kill(chr, 1);   // fills the gauge and plays the start effect
        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL); // the client's answer: box, one supply
        kill(chr, 5);   // swallowed by the box

        assertEquals(ShadowSupplies.MAX_SUPPLIES - 1, ShadowSupplies.supplies(chr));
        assertEquals(0, ShadowSupplies.gauge(chr));
    }

    @Test
    public void theBoxesOwnDeathFreesTheGaugeAndIsNotCounted() {
        Char chr = player();
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 1));
        kill(chr, 1);
        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL);

        Mob box = mock(Mob.class);
        when(box.getField()).thenReturn(field);
        when(box.getTemplateId()).thenReturn(ShadowSupplies.BOX);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(box.getDamageDone()).thenReturn(damage);
        ShadowSupplies.onMobKilled(box);

        assertFalse(chr.getSession().has(ShadowSupplies.boxUpKey()));
        assertEquals(0, ShadowSupplies.gauge(chr));

        // the next kill fills the new gauge
        kill(chr, 1);
        assertEquals(1, ShadowSupplies.gauge(chr));
    }

    @Test
    public void aKillWhileTheSkillIsOffDoesNotCount() {
        Char chr = player();
        ShadowSupplies.onButton(chr, WINDOW, ShadowSupplies.BUTTON_ON);

        kill(chr, 5);

        assertEquals(0, ShadowSupplies.gauge(chr));
        assertEquals(ShadowSupplies.MAX_SUPPLIES, ShadowSupplies.supplies(chr));
    }

    @Test
    public void noSupplyLeftMeansNoGauge() {
        Char chr = player();
        set(chr, SUPPLY, "feverCnt", "0");

        kill(chr, 5);

        assertEquals(0, ShadowSupplies.gauge(chr));
        assertEquals(0, ShadowSupplies.supplies(chr));
    }

    @Test
    public void theGaugeDoesNotRunPast500() {
        Char chr = player();
        set(chr, SUPPLY, "mobCnt", String.valueOf(ShadowSupplies.GAUGE - 2));

        kill(chr, 6);

        // two kills reach 500 and start the effect; its answer summons the box (spending one supply); the four
        // after it are swallowed, as while the box is up
        ShadowSupplies.onSkillStartRequest(chr, ShadowSupplies.SKILL);
        assertEquals(ShadowSupplies.MAX_SUPPLIES - 1, ShadowSupplies.supplies(chr));
        assertEquals(0, ShadowSupplies.gauge(chr));
    }

    @Test
    public void monstersOutsideTheTwentyLevelBandDoNotCount() {
        Char chr = player();
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn((int) chr.getLevel() + 21);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);

        ShadowSupplies.onMobKilled(mob);

        assertEquals(0, ShadowSupplies.gauge(chr));
    }
}
