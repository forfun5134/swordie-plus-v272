package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.swordie.ms.loaders.QuestData;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;

/**
 * A Challenger boss mission's clear and claim against GMS gms-1115-v272-bowmaster 1355 Channel 1: the Chaos Zakum body
 * dies at 15:15:51.493 (506083 IsPracticeMode=0, 506083 COMPLETE, the success line), and the player's start-script
 * request for 506123 at 15:15:53.829 is answered at 15:15:53.880 (506123 COMPLETE, no started record) and
 * 15:15:53.924 (two empty INVENTORY_OPERATIONs after the points records).
 */
public class ChallengerMissionClaimTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;
    private static final int ZAKUM_CHAOS_MISSION = 506123;
    private static final int DEFEAT_ZAKUM_CHAOS = 506083;
    private static final int FILETIME_CHARS = 16;
    private static final int MASTER_MEDAL_QUEST = 103074;

    private final Map<String, Integer> records = new HashMap<>();
    private final List<OutPacket> sent = new ArrayList<>();
    private AccountLedger old;
    private MockedStatic<ChallengerWorld> world;
    private MockedStatic<ChallengerSeason> season;
    private MockedStatic<EventGifts> gifts;

    @Before
    public void setUp() {
        old = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                records.put(accId + ":" + key, amount);
                return true;
            }
        });
        world = mockStatic(ChallengerWorld.class);
        world.when(() -> ChallengerWorld.isChallenger(any(Char.class))).thenReturn(true);
        season = mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        LocalDateTime now = ChallengerSeason.nowUtc();
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(1),
                now.plusDays(1), now.minusDays(1), now.plusDays(1), 5, 64));
        gifts = mockStatic(EventGifts.class);
    }

    @After
    public void tearDown() {
        gifts.close();
        season.close();
        world.close();
        ChallengerMissions.useLedger(old);
    }

    private Char character(int id, int... done) {
        Char chr = spy(MockUtil.createPlayer(id, ACCOUNT, "Challenger" + id, 285));
        QuestManager qm = new QuestManager(chr);
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(qm).when(chr).getQuestManager();
        qm.getQuests().put(DEFEAT_ZAKUM_CHAOS, new Quest(DEFEAT_ZAKUM_CHAOS, QuestStatus.Started));
        for (int quest : done) {
            Quest q = new Quest(quest, QuestStatus.Completed);
            qm.getQuests().put(quest, q);
        }
        return chr;
    }

    private static ChallengerMissions.Mission zakumChaos() {
        return ChallengerMissions.bossClaim(ZAKUM_CHAOS_MISSION);
    }

    private int points() {
        return records.getOrDefault(ACCOUNT + ":s" + SEASON + ":points", 0);
    }

    private int coins() {
        return records.getOrDefault(ACCOUNT + ":s" + SEASON + ":coins", 0);
    }

    private static void assertCompleteRecord(String head, OutPacket packet) {
        String bytes = hex(packet).replace(" ", "");
        assertEquals(head.replace(" ", "").length() + FILETIME_CHARS, bytes.length());
        assertEquals(head.replace(" ", ""), bytes.substring(0, bytes.length() - FILETIME_CHARS));
    }

    /** The mission pays into the account's point record now; the old coin items are never handed out. */
    private void assertNoCoinItems() {
        gifts.verify(() -> EventGifts.give(any(Char.class), eq(ChallengerMissions.CHALLENGER_COIN), anyInt(),
                anyString()), never());
        gifts.verify(() -> EventGifts.give(any(Char.class), eq(ChallengerMissions.ADVANCED_CHALLENGER_COIN),
                anyInt(), anyString()), never());
    }

    @Test
    public void theClearWritesGmsRecordAndGivesNothing() {
        Char chr = character(1);
        ChallengerMissions.markDone(chr, zakumChaos());
        assertEquals(3, sent.size());
        assertBytes("B500 0D E3B80700 1000 49735072616374696365 4D6F64653D30", sent.get(0));
        assertCompleteRecord("B500 01 E3B80700 02", sent.get(1));
        assertBytes("B500 0B 4D00 5B4368616C6C656E67657220576F726C64204D697373696F6E5D20596F75207375636365656465"
                + "6420696E2074686520446566656174205A616B756D20284368616F7329206D697373696F6E2E", sent.get(2));
        assertTrue(chr.getQuestManager().hasQuestCompleted(DEFEAT_ZAKUM_CHAOS));
        assertNull("the claim waits for the player", chr.getQuestManager().getQuestById(ZAKUM_CHAOS_MISSION));
        assertEquals(0, points());
        assertEquals(0, coins());
        assertNoCoinItems();
    }

    @Test
    public void theClaimCompletesTheMissionQuestAndPaysOnce() {
        Char chr = character(1, DEFEAT_ZAKUM_CHAOS);
        assertTrue(ChallengerMissions.claim(chr, ZAKUM_CHAOS_MISSION));
        assertTrue(sent.size() >= 3);
        assertCompleteRecord("B500 01 0BB90700 02", sent.get(0));
        // the points and tier records come next; the claim closes with the two empty inventory operations
        assertBytes("9600 00 00 00000000 00", sent.get(sent.size() - 2));
        assertBytes("9600 00 00 00000000 00", sent.get(sent.size() - 1));
        assertEquals(zakumChaos().points(), points());
        assertEquals(zakumChaos().coins(), coins());
        assertNoCoinItems();

        sent.clear();
        assertFalse("a second click", ChallengerMissions.claim(chr, ZAKUM_CHAOS_MISSION));
        assertTrue(sent.isEmpty());
        assertEquals(zakumChaos().points(), points());
        assertEquals(zakumChaos().coins(), coins());
        assertNoCoinItems();
    }

    @Test
    public void aMissionNotDoneClaimsNothing() {
        Char chr = character(1);
        assertFalse(ChallengerMissions.claim(chr, ZAKUM_CHAOS_MISSION));
        assertTrue(sent.isEmpty());
        assertNull(chr.getQuestManager().getQuestById(ZAKUM_CHAOS_MISSION));
        assertEquals(0, points());
        assertEquals(0, coins());
        assertNoCoinItems();
        assertFalse("not a boss mission quest", ChallengerMissions.claim(character(1, DEFEAT_ZAKUM_CHAOS),
                DEFEAT_ZAKUM_CHAOS));
    }

    @Test
    public void aRelogBetweenTheClearAndTheClaimPaysOnce() {
        ChallengerMissions.markDone(character(1), zakumChaos());
        Char relogged = character(1, DEFEAT_ZAKUM_CHAOS);
        assertTrue(ChallengerMissions.claim(relogged, ZAKUM_CHAOS_MISSION));
        Char again = character(1, DEFEAT_ZAKUM_CHAOS, ZAKUM_CHAOS_MISSION);
        assertFalse(ChallengerMissions.claim(again, ZAKUM_CHAOS_MISSION));
        assertEquals(zakumChaos().points(), points());
        assertEquals(zakumChaos().coins(), coins());
        assertNoCoinItems();
    }

    @Test
    public void anotherCharacterOfTheAccountShowsItDoneWithoutPay() {
        assertTrue(ChallengerMissions.claim(character(1, DEFEAT_ZAKUM_CHAOS), ZAKUM_CHAOS_MISSION));
        Char alt = character(2, DEFEAT_ZAKUM_CHAOS);
        assertFalse(ChallengerMissions.claim(alt, ZAKUM_CHAOS_MISSION));
        assertTrue(alt.getQuestManager().hasQuestCompleted(ZAKUM_CHAOS_MISSION));
        assertEquals(zakumChaos().points(), points());
        assertEquals(zakumChaos().coins(), coins());
        assertNoCoinItems();
    }

    @Test
    public void aClearWithoutTheStartedDefeatQuestWritesNothing() {
        Char chr = character(1);
        chr.getQuestManager().getQuests().remove(DEFEAT_ZAKUM_CHAOS);
        ChallengerMissions.markDone(chr, zakumChaos());
        assertTrue(sent.isEmpty());
    }

    /** challenger-tiers.tsv: Master needs its points and the Defeat Mayrin (Normal) quest's mission claimed. */
    @Test
    public void theMayrinClaimReachesTheMasterTier() {
        int mayrinMission = 506149;
        int defeatMayrin = 506109;
        ChallengerMissions.Mission mayrin = ChallengerMissions.bossClaim(mayrinMission);
        String key = ACCOUNT + ":s" + SEASON + ":";
        records.put(key + "points", 70000 - mayrin.points());
        records.put(key + "tier", 7);
        Char chr = character(1, defeatMayrin, MASTER_MEDAL_QUEST);
        assertTrue(ChallengerMissions.claim(chr, mayrinMission));
        assertEquals(8, (int) records.get(key + "tier"));
    }

    @Test
    public void everyBossMissionIsClaimedByItsQuest() {
        for (ChallengerMissions.Mission m : ChallengerMissions.missions()) {
            assertEquals(m.quest() + "", m.kind() == ChallengerMissions.Kind.BOSS,
                    ChallengerMissions.isBossClaim(m.quest()));
        }
    }
}
