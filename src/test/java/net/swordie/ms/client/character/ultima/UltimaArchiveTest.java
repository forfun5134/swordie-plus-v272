package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * The Operation Ultima Ultima Archive (window 1797): the twelve view records (buttons 2000..2011) and the six rewards
 * they open (buttons 6001..6006).
 */
public class UltimaArchiveTest {

    private static final int WINDOW = UltimaArchive.WINDOW;
    private static final int VIEW_COUNT = UltimaArchive.RECORD;
    private static final int LADDER = UltimaReport.LADDER_RECORD;
    private static final int LADDER_2 = UltimaReport.LADDER_RECORD_2;

    /** The twelve row buttons and the six reward buttons the window sends. */
    private static final int FIRST_ROW = 2000;
    private static final int FIRST_REWARD = 6001;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @Before
    public void setUp() {
        // inside the Event List tab 4, row 1 period the Operation Ultima windows share (202611110000..202702092359)
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE,
                Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
    }

    @After
    public void tearDown() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        gifts.close();
        questData.close();
    }

    private static Char player() {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.getAvatarData().getCharacterStat().setName("Ultima");
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setQuestManager(new QuestManager(chr));
        // the archive only opens for characters that finished the story quest
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        return chr;
    }

    /** Claims the first {@code count} Supply Report steps, which is what the archive's rows count. */
    private static void withClaims(Char chr, int count) {
        for (int step = 1; step <= count; step++) {
            chr.getScriptManager().setQRValue(step <= 35 ? LADDER : LADDER_2, String.valueOf(step), "2");
        }
    }

    private static String get(Char chr, String key) {
        return chr.getScriptManager().getQRValue(VIEW_COUNT, key);
    }

    private static int getInt(Char chr, String key) {
        String value = get(chr, key);
        return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private void verifyGifts(int times) {
        gifts.verify(() -> EventGifts.give(any(), anyInt(), anyInt(), anyString()), times(times));
    }

    @Test
    public void aRewardAtItsRequiredViewsPaysOnce() {
        Char chr = player();
        withClaims(chr, 10);

        // two views: rows 1 and 2 open at 5 and 10 claims, and two views open reward 1
        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);
        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW + 1);

        assertEquals(2, getInt(chr, "viewCnt"));
        assertEquals(2, UltimaArchive.rowState(chr, 1));
        assertEquals(1, UltimaArchive.rewardState(chr, 1));
        // a view itself gives nothing; only the reward buttons pay
        verifyGifts(0);

        UltimaArchive.onButton(chr, WINDOW, FIRST_REWARD);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832303), eq(1), contains("reward 1")));
        assertEquals(2, UltimaArchive.rewardState(chr, 1));
    }

    @Test
    public void aClaimBelowTheRequirementRefuses() {
        Char chr = player();
        // four claims: the first row opens on the fifth
        withClaims(chr, 4);

        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);

        assertEquals(0, UltimaArchive.rowState(chr, 1));
        assertEquals(0, getInt(chr, "viewCnt"));

        // and a reward whose r key was never set is not claimable, whatever the view count says
        UltimaArchive.onButton(chr, WINDOW, FIRST_REWARD);

        assertEquals(0, UltimaArchive.rewardState(chr, 1));
        verifyGifts(0);
    }

    @Test
    public void aSecondClaimRefuses() {
        Char chr = player();
        withClaims(chr, 10);

        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);

        // the same row twice is one view, and the "completed" button of a viewed row pays nothing either
        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);
        UltimaArchive.onButton(chr, WINDOW, 4000);

        assertEquals(1, getInt(chr, "viewCnt"));
        assertEquals(2, UltimaArchive.rowState(chr, 1));
        verifyGifts(0);
    }

    @Test
    public void theTwelfthMilestoneCapsOutAtTwelveViewsAndSixRewards() {
        Char chr = player();
        withClaims(chr, 60);

        for (int row = 0; row < 12; row++) {
            UltimaArchive.onButton(chr, WINDOW, FIRST_ROW + row);
        }

        assertEquals(12, getInt(chr, "viewCnt"));
        assertEquals(12, UltimaArchive.views(chr));
        for (int row = 1; row <= 12; row++) {
            assertEquals(2, UltimaArchive.rowState(chr, row));
        }
        for (int tier = 1; tier <= 6; tier++) {
            assertEquals(1, UltimaArchive.rewardState(chr, tier));
        }

        // the last row is the last milestone: viewing it again, or sending its completed button, changes nothing
        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW + 11);
        UltimaArchive.onButton(chr, WINDOW, 4011);

        assertEquals(12, getInt(chr, "viewCnt"));
        verifyGifts(0);

        // six rewards, each once
        for (int tier = 0; tier < 6; tier++) {
            UltimaArchive.onButton(chr, WINDOW, FIRST_REWARD + tier);
        }

        verifyGifts(6);
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832303), eq(1), anyString()));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(3019832), eq(1), anyString()));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832304), eq(1), anyString()));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832305), eq(1), anyString()));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832307), eq(1), anyString()));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(2832308), eq(1), anyString()));

        for (int tier = 0; tier < 6; tier++) {
            UltimaArchive.onButton(chr, WINDOW, FIRST_REWARD + tier);
        }

        verifyGifts(6);
        for (int tier = 1; tier <= 6; tier++) {
            assertEquals(2, UltimaArchive.rewardState(chr, tier));
        }
    }

    @Test
    public void aRewardNeedsItsOwnTier() {
        Char chr = player();
        withClaims(chr, 60);
        // one view opens nothing: reward 1 needs two
        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);

        assertEquals(0, UltimaArchive.rewardState(chr, 1));

        UltimaArchive.onButton(chr, WINDOW, FIRST_REWARD);

        verifyGifts(0);
        assertEquals(0, UltimaArchive.rewardState(chr, 1));
    }

    /** 600530:now is the row on screen (the description windows switch on it); viewCnt keeps its own count. */
    @Test
    public void viewingARowWritesNowAndKeepsTheViewCount() {
        Char chr = player();
        withClaims(chr, 10);

        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);

        assertEquals("1", get(chr, "now"));
        assertEquals("1", get(chr, "viewCnt"));

        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW + 1);

        assertEquals("2", get(chr, "now"));
        assertEquals("2", get(chr, "viewCnt"));
    }

    /** 600530's write after the first view: MESSAGE (0xB5), type 13, the record id little-endian, the string. */
    @Test
    public void viewingARowReachesTheClientAsThe600530Record() {
        Char chr = player();
        withClaims(chr, 10);

        UltimaArchive.onButton(chr, WINDOW, FIRST_ROW);

        Quest archive = chr.getQuestManager().getQuestById(VIEW_COUNT);
        // 600530, then "viewCnt=1;v0=2;v1=1;now=1": the rows the ten claims opened, the viewed row and its number
        assertBytes("B500 0D D2290900 1900 76696577436E743D313B76303D323B76313D313B6E6F773D31",
                WvsContext.message(MessagePacket.questRecordExMessage(archive)));
    }
}
