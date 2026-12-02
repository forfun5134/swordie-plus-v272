package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The Operation Ultima Training Report (window 1796): the Defence Mission kill counter and its claim, the two Training
 * Card purchases and the 17 trainable skills.
 */
public class UltimaTrainingTest {

    private static final int WINDOW = UltimaTraining.WINDOW;
    private static final int CARDS = UltimaTraining.CARD_RECORD;
    private static final int DEFENCE = UltimaTraining.DEFENCE_RECORD;
    private static final int KILLS = UltimaTraining.KILL_RECORD;
    private static final int CREDITS = UltimaTraining.CREDIT_RECORD;

    private static final int BUY_COMBAT = 1004;
    private static final int BUY_SPECIAL = 1005;
    private static final int RESET = 1003;
    private static final int CLAIM = 1002;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    private Field field;

    @Before
    public void setUp() {
        // inside the Event List tab 4, row 1 period the sub-events share (202611110000..202702092359)
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
        field = mock(Field.class);
    }

    @After
    public void tearDown() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        questData.close();
    }

    private Char player(int maplePoints) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.getAvatarData().getCharacterStat().setName("Ultima");
        chr.getAvatarData().getCharacterStat().setLevel(200);
        Account account = new Account(7, WorldId.Scania.getVal());
        account.setNxPrepaid(maplePoints);
        chr.setAccount(account);
        chr.setQuestManager(new QuestManager(chr));
        chr.setSkills(new java.util.HashSet<>());
        // the Training Report's Event List entry shows for characters that finished the story quest
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        chr.setField(field);
        UltimaTraining.sync(chr);
        return chr;
    }

    private void kill(Char chr) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn((int) chr.getLevel());
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);
        UltimaTraining.onMobKilled(mob);
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest != null) {
            quest.setProperty(key, value);
        }
    }

    private static int get(Char chr, int record, String key) {
        String value = chr.getScriptManager().getQRValue(record, key);
        return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    @Test
    public void openingTheWindowAfterTheWeeklyResetStartsTheNewWeek() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "9612");
        set(chr, DEFENCE, "wCnt", "3");
        set(chr, DEFENCE, "resetDate", "26/11/11");

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC));
        UltimaTraining.onOpen(chr);

        assertEquals("the kills start the new week at 0", 0, UltimaTraining.kills(chr));
        assertEquals("the claims start the new week at 0", 0, UltimaTraining.claimed(chr));
        assertEquals("the reset date is the new Wednesday", "26/11/25",
                chr.getScriptManager().getQRValue(DEFENCE, "resetDate"));
    }

    @Test
    public void openingHealsACardExThatLostItsLevels() {
        Char chr = player(0);
        Quest card = chr.getQuestManager().getQuestById(CARDS);
        card.setQrValueEx("sp1=33;sp2=38;totalSp1=30;totalSp2=30");

        UltimaTraining.onOpen(chr);

        assertEquals("the ex message is the whole record again", card.getQRValue(), card.exMessageValue());
        org.junit.Assert.assertTrue("the levels are back", card.exMessageValue().contains("9=")
                && card.exMessageValue().contains("0="));
    }

    @Test
    public void aTrainWriteKeepsTheOtherQuestExKeys() {
        Char chr = player(0);
        Quest loaded = QuestData.createQuestFromId(CARDS);
        loaded.setQrValue("start=1;sp1=23;sp2=28;0=3");
        loaded.setQrValueEx("start=1;sp1=23;sp2=28;0=3");
        chr.getQuestManager().getQuests().put(CARDS, loaded);

        UltimaTraining.trainFromDialog(chr, 0);

        assertEquals("the trained level", "4", loaded.getProperty("0"));
        assertEquals("the 3 -> 4 level costs 12 cards", "11", clientValue(chr, CARDS, "sp1"));
        assertEquals("the other card kind is untouched", "28", clientValue(chr, CARDS, "sp2"));
    }

    @Test
    public void levelTwoToThreeCostsFiveCards() {
        Char chr = player(0);
        set(chr, CARDS, "0", "2");
        set(chr, CARDS, "sp1", "6");

        UltimaTraining.trainFromDialog(chr, 0);

        assertEquals("the level reached", 3, UltimaTraining.level(chr, 0));
        assertEquals("the LevelUpReq cost of level 3", 1, UltimaTraining.cards(chr, false));
    }

    @Test
    public void aTrainWriteUpdatesTheRecordAndSpendsTheCard() {
        Char chr = player(0);
        set(chr, CARDS, "0", "0");
        set(chr, CARDS, "sp1", "3");

        UltimaTraining.trainFromDialog(chr, 0);

        assertEquals("the trained level reaches the record", 1, UltimaTraining.level(chr, 0));
        assertEquals("the card is spent", 2, UltimaTraining.cards(chr, false));
    }

    @Test
    public void openingTheWindowHealsTheRecordAndExKillCopies() {
        Char chr = player(0);
        Quest quest = chr.getQuestManager().getQuestById(KILLS);
        quest.setProperty("m0", "4000");
        quest.setPropertyEx("m0", "9612");

        UltimaTraining.onOpen(chr);

        assertEquals("the record is the week's kills", 4000, UltimaTraining.kills(chr));
        assertEquals("the client's copy is healed from the record", "4000", clientValue(chr, KILLS, "m0"));
    }

    @Test
    public void theWeeklyResetWritesTheQuestExCopyTheClientReads() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "9612");
        assertEquals("9612", clientValue(chr, KILLS, "m0"));

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC));
        UltimaTraining.onOpen(chr);
        assertEquals("the client's counter starts the new week at 0", "0", clientValue(chr, KILLS, "m0"));
        assertEquals(0, UltimaTraining.kills(chr));

        kill(chr);
        assertEquals("a new kill reaches the client", "1", clientValue(chr, KILLS, "m0"));
        assertEquals(1, UltimaTraining.kills(chr));
    }

    private static String clientValue(Char chr, int record, String key) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            return null;
        }
        for (String part : quest.exMessageValue().split(";")) {
            int split = part.indexOf('=');
            if (split > 0 && part.substring(0, split).equals(key)) {
                return part.substring(split + 1);
            }
        }
        return null;
    }

    @Test
    public void oneCompletionPays800CreditsAndFiveOfEachCardOnce() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "2000");

        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        assertEquals(800, get(chr, CREDITS, "point"));
        assertEquals(5, UltimaTraining.cards(chr, false));
        assertEquals(5, UltimaTraining.cards(chr, true));
        assertEquals(1, UltimaTraining.claimed(chr));

        // the second click has no second completion behind it
        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        assertEquals(800, get(chr, CREDITS, "point"));
        assertEquals(5, UltimaTraining.cards(chr, false));
        assertEquals(5, UltimaTraining.cards(chr, true));
        assertEquals(1, UltimaTraining.claimed(chr));
    }

    @Test
    public void fourThousandKillsPayTwoCompletions() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "4000");

        UltimaTraining.onButton(chr, WINDOW, CLAIM);
        UltimaTraining.onButton(chr, WINDOW, CLAIM);
        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        assertEquals(2, UltimaTraining.claimed(chr));
        assertEquals(1600, get(chr, CREDITS, "point"));
        assertEquals(10, UltimaTraining.cards(chr, false));
        assertEquals(10, UltimaTraining.cards(chr, true));
    }

    @Test
    public void theKillCounterStopsAt10000AndFiveCompletions() {
        Char chr = player(0);

        for (int i = 0; i < UltimaTraining.KILLS_PER_WEEK + 50; i++) {
            kill(chr);
        }

        assertEquals(10_000, UltimaTraining.kills(chr));
        assertEquals(5, UltimaTraining.earned(chr));

        // the sixth completion has nothing behind it: five are the week's cap
        for (int i = 0; i < 6; i++) {
            UltimaTraining.onButton(chr, WINDOW, CLAIM);
        }
        assertEquals(5, UltimaTraining.claimed(chr));
        assertEquals(5 * 800, get(chr, CREDITS, "point"));
    }

    @Test
    public void theEventStopsAt60Completions() {
        Char chr = player(0);
        set(chr, DEFENCE, "wTotalCnt", "60");
        set(chr, KILLS, "m0", "2000");

        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        assertEquals(0, UltimaTraining.claimed(chr));
        assertEquals(0, get(chr, CREDITS, "point"));
        assertEquals(0, UltimaTraining.cards(chr, false));
    }

    /**
     * GMS's write: 600531 gains getSpDate=261126 (yyMMdd) and wTotalCnt, and totalSp1/totalSp2
     * are written on 506005 and on 600533 beside sp1/sp2.
     */
    @Test
    public void aClaimWritesTheClaimDateAndBothTotalCardCounts() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "2000");

        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        // the test clock's yyMMdd is 261118
        assertEquals("261118", chr.getScriptManager().getQRValue(DEFENCE, "getSpDate"));
        assertEquals("1", chr.getScriptManager().getQRValue(DEFENCE, "wTotalCnt"));
        assertEquals("5", chr.getScriptManager().getQRValue(CARDS, "totalSp1"));
        assertEquals("5", chr.getScriptManager().getQRValue(CARDS, "totalSp2"));
        assertEquals("5", chr.getScriptManager().getQRValue(UltimaTraining.SPARE_RECORD, "totalSp1"));
        assertEquals("5", chr.getScriptManager().getQRValue(UltimaTraining.SPARE_RECORD, "totalSp2"));
    }

    /** 600533's last write of the claim: MESSAGE (0xB5), type 13, the record id, the string. */
    @Test
    public void theClaimReachesTheClientAsThe600533Record() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "2000");

        UltimaTraining.onButton(chr, WINDOW, CLAIM);

        Quest spare = chr.getQuestManager().getQuestById(UltimaTraining.SPARE_RECORD);
        // 600533, then the claim's totals: "sparePass1=1;sparePass2=1;totalSp1=5;totalSp2=5"
        assertBytes("B500 0D D5290900 2F00 737061726550617373313D313B737061726550617373323D313B746F74616C5370313D353B746F74616C5370323D35",
                WvsContext.message(MessagePacket.questRecordExMessage(spare)));
    }

    @Test
    public void aCardCosts1000MaplePointsAndRefusesWhenShort() {
        Char chr = player(1000);

        UltimaTraining.onButton(chr, WINDOW, BUY_COMBAT);

        assertEquals(0, chr.getNX());
        assertEquals(1, UltimaTraining.cards(chr, false));
        assertEquals(0, UltimaTraining.cards(chr, true));

        // the balance is spent: the second card is refused and nothing moves
        UltimaTraining.onButton(chr, WINDOW, BUY_SPECIAL);

        assertEquals(0, chr.getNX());
        assertEquals(1, UltimaTraining.cards(chr, false));
        assertEquals(0, UltimaTraining.cards(chr, true));
    }

    @Test
    public void aSpecialCardComesFromTheSecondButton() {
        Char chr = player(1000);

        UltimaTraining.onButton(chr, WINDOW, BUY_SPECIAL);

        assertEquals(0, chr.getNX());
        assertEquals(0, UltimaTraining.cards(chr, false));
        assertEquals(1, UltimaTraining.cards(chr, true));
    }

    @Test
    public void trainingNeedsTheCardOfItsKind() {
        Char chr = player(0);
        set(chr, CARDS, "sp1", "1");

        // slot 11 is a Special skill: the Combat card does not train it
        UltimaTraining.onButton(chr, WINDOW, 6800 + 11);

        assertEquals(0, UltimaTraining.level(chr, 11));
        assertEquals(1, UltimaTraining.cards(chr, false));

        // slot 0 is a Combat skill
        UltimaTraining.onButton(chr, WINDOW, 6800);

        assertEquals(1, UltimaTraining.level(chr, 0));
        assertEquals(0, UltimaTraining.cards(chr, false));
    }

    @Test
    public void trainingStopsAtLevel6() {
        Char chr = player(0);
        set(chr, CARDS, "sp1", "1");
        set(chr, CARDS, "0", "6");

        UltimaTraining.onButton(chr, WINDOW, 6800);

        assertEquals(6, UltimaTraining.level(chr, 0));
        assertEquals(1, UltimaTraining.cards(chr, false));
    }

    @Test
    public void resetClearsTheLevelsAndReturnsTheCards() {
        Char chr = player(0);
        set(chr, CARDS, "0", "2");
        set(chr, CARDS, "5", "3");
        set(chr, CARDS, "11", "1");

        UltimaTraining.onButton(chr, WINDOW, RESET);

        for (UltimaTraining.Skill skill : UltimaTraining.skills()) {
            assertEquals(0, UltimaTraining.level(chr, skill.slot()));
        }
        // slot 0 at Lv. 2 spent 1+2, slot 5 at Lv. 3 spent 1+2+5; slot 11 at Lv. 1 spent 1
        assertEquals(11, UltimaTraining.cards(chr, false));
        assertEquals(1, UltimaTraining.cards(chr, true));
    }

    @Test
    public void theWeeklyResetClearsTheKillsAndClaims() {
        Char chr = player(0);
        set(chr, KILLS, "m0", "6000");
        set(chr, DEFENCE, "wCnt", "3");
        set(chr, DEFENCE, "resetDate", "26/11/11");

        // the weekly reset runs on the next click, as the neighbours' does
        UltimaTraining.onButton(chr, WINDOW, RESET);

        assertEquals(0, UltimaTraining.kills(chr));
        assertEquals(0, UltimaTraining.claimed(chr));
        assertEquals("26/11/18", chr.getScriptManager().getQRValue(DEFENCE, "resetDate"));
    }
}

