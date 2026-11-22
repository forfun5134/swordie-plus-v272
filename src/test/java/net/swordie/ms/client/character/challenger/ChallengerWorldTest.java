package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.WzXml;
import net.swordie.ms.client.character.challenger.ChallengerLeap.Facts;
import net.swordie.ms.client.character.challenger.ChallengerMissions.Mission;
import net.swordie.ms.client.character.challenger.ChallengerMissions.Tier;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.world.WorldType;
import org.junit.Test;
import org.w3c.dom.Element;

import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.swordie.ms.loaders.QuestData;
import org.junit.After;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/** Challenger World: the season settings, the account rules, the missions and tiers, and the World Leap rules. */
public class ChallengerWorldTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final Map<String, String> SEASON = Map.of(
            "event.challenger.season", "4",
            "event.challenger.start", "2026-11-11T14:00",
            "event.challenger.end", "2027-02-09T23:59",
            "event.challenger.leapStart", "2026-11-11T00:00",
            "event.challenger.leapEnd", "2027-02-09T23:59",
            "event.challenger.maxCharacters", "5",
            "event.challenger.inventorySlots", "48");

    private static ChallengerSeason season() {
        return ChallengerSeason.of(SEASON::get);
    }

    @Test
    public void theSeasonComesFromTheDefaults() throws Exception {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream("resources/server.defaults.properties")) {
            p.load(in);
        }
        ChallengerSeason fromDefaults = ChallengerSeason.of(p::getProperty);
        assertEquals(season(), fromDefaults);
        assertTrue(fromDefaults.isRunning(LocalDateTime.of(2026, 12, 1, 12, 0)));
        assertTrue(!fromDefaults.isRunning(LocalDateTime.of(2027, 2, 10, 0, 0)));
        assertTrue(fromDefaults.isLeapOpen(LocalDateTime.of(2026, 11, 13, 4, 44)));
        assertTrue(!fromDefaults.isLeapOpen(LocalDateTime.of(2026, 11, 10, 23, 0)));
        assertTrue(!fromDefaults.isLeapOpen(LocalDateTime.of(2027, 2, 10, 0, 0)));
    }

    @Test
    public void aMissingOrWrongSeasonSettingMeansNoSeason() {
        assertNull(ChallengerSeason.of(key -> key.endsWith("leapEnd") ? null : SEASON.get(key)));
        assertNull(ChallengerSeason.of(key -> key.endsWith("start") ? "11/11/2026" : SEASON.get(key)));
    }

    @Test
    public void anAccountHasFiveCharactersAndOneChallengerType() {
        int i = ChallengerWorld.LOCK_INTERACTIVE;
        int h = ChallengerWorld.LOCK_HEROIC;
        assertNull(ChallengerWorld.creationBlocker(4, 5, i, List.of()));
        assertNotNull(ChallengerWorld.creationBlocker(5, 5, i, List.of()));
        assertNull(ChallengerWorld.creationBlocker(0, 5, i, List.of(AccountLedger.NONE, i)));
        assertNotNull(ChallengerWorld.creationBlocker(0, 5, i, List.of(h)));
        assertNotNull(ChallengerWorld.creationBlocker(0, 5, h, List.of(AccountLedger.NONE, i)));
        assertEquals(h, ChallengerWorld.lockOf(WorldType.Reboot));
        assertEquals(i, ChallengerWorld.lockOf(WorldType.Normal));
    }

    @Test
    public void levelMissionsCountEachLevelReached() {
        List<Mission> due = ChallengerMissions.levelMissions(259, 262);
        assertEquals(List.of(506048, 506049, 506050), due.stream().map(Mission::quest).toList());
        assertEquals(3600, due.stream().mapToInt(Mission::points).sum());
        assertEquals(3600, due.stream().mapToInt(Mission::coins).sum());
        assertTrue(ChallengerMissions.levelMissions(200, 259).isEmpty());
        assertEquals(31, ChallengerMissions.levelMissions(0, 300).size());
    }

    @Test
    public void aPaidLevelMissionWritesItsWindowRow() {
        Map<String, Integer> paid = new HashMap<>();
        AccountLedger old = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return paid.getOrDefault(accId + "/" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return paid.putIfAbsent(accId + "/" + key, amount) == null;
            }
        });
        try {
            paid.put("3/s4:m:506060", 1);
            paid.put("3/s4:points", 700);
            Char chr = new Char();
            chr.setAvatarData(new AvatarData());
            chr.getAvatarData().setCharacterStat(new CharacterStat(true));
            chr.getAvatarData().getCharacterStat().setLevel(272);
            chr.setId(1000001);
            chr.setAccount(new Account(3, 52));
            chr.setQuestManager(new QuestManager(chr));

            ChallengerMissions.syncMainMissions(chr, season());

            Quest row = chr.getQuestManager().getQuestById(ChallengerMissions.MAIN_MISSION_RECORD);
            assertNotNull(row);
            assertEquals("1", row.getProperty("272"));
            assertEquals("700", row.getProperty("point"));
        } finally {
            ChallengerMissions.useLedger(old);
        }
    }

    @Test
    public void bossClearsCountForTheirMission() {
        assertEquals(List.of(506123), ChallengerMissions.bossMissions("Zakum|Chaos").stream().map(Mission::quest).toList());
        List<Mission> lotus = ChallengerMissions.bossMissions("Lotus|Extreme");
        assertEquals(1, lotus.size());
        assertEquals("Lotus|Hard", lotus.get(0).key());
        assertEquals(1500, lotus.get(0).points());
        Mission seren = ChallengerMissions.bossMissions("Chosen Seren|Hard").get(0);
        assertEquals(30, seren.advanced());
        assertTrue(ChallengerMissions.bossMissions("Zakum|Normal").isEmpty());
    }

    @Test
    public void everyBossMissionNamesABossClearOrWaitsForOne() {
        Set<String> clears = BossFirstClearModule.clearKeys();
        for (Mission m : ChallengerMissions.missions()) {
            if (m.kind() != ChallengerMissions.Kind.BOSS) {
                continue;
            }
            assertTrue(m.key(), clears.contains(m.key()));
            for (String also : m.also().split(",")) {
                assertTrue(also, also.isEmpty() || clears.contains(also));
            }
        }
    }

    @Test
    public void tiersNeedTheirPointsAndTheirMayrinClears() {
        assertEquals(0, ChallengerMissions.tiersReached(4999, q -> true));
        assertEquals(1, ChallengerMissions.tiersReached(5000, q -> true));
        assertEquals(7, ChallengerMissions.tiersReached(95000, q -> false));
        assertEquals(8, ChallengerMissions.tiersReached(95000, q -> q == 506109));
        assertEquals(9, ChallengerMissions.tiersReached(95000, q -> true));
        List<Tier> tiers = ChallengerMissions.tiers();
        assertEquals("Challenger", tiers.get(tiers.size() - 1).name());
    }

    @Test
    public void theMissionQuestsAreChallengerWorldQuests() {
        WzXml.file("Quest.wz/QuestData/506048.img.xml");
        for (Mission m : ChallengerMissions.missions()) {
            Element q = WzXml.root("Quest.wz/QuestData/" + m.quest() + ".img.xml");
            assertNotNull(m.quest() + " name", WzXml.value(q, "QuestInfo/name"));
            if (m.done() != 0) {
                Element done = WzXml.root("Quest.wz/QuestData/" + m.done() + ".img.xml");
                assertTrue(m.done() + " is a Defeat quest", WzXml.value(done, "QuestInfo/name").contains("Defeat"));
                assertEquals("48", WzXml.value(done, "Check/0/worldList/0"));
            }
            if (m.kind() == ChallengerMissions.Kind.LEVEL) {
                assertEquals(m.key(), WzXml.value(q, "Check/0/lvmin"));
            }
        }
        for (Tier t : ChallengerMissions.tiers()) {
            Element q = WzXml.root("Quest.wz/QuestData/" + t.quest() + ".img.xml");
            assertEquals(t.name(), String.valueOf(t.medal()), WzXml.value(q, "QuestInfo/viewMedalItem"));
            assertTrue(t.name(), WzXml.value(q, "QuestInfo/name").endsWith(t.name()));
        }
    }

    private static Facts leap(LocalDateTime now, WorldType from, WorldType to) {
        return new Facts(true, season(), now, 1, from, to, false, false, false, false, false, false, false, false);
    }

    @Test
    public void aLeapingCharacterStartsInQuanahsInspectorGeneralsOffice() {
        Char chr = new Char();
        AvatarData avatar = new AvatarData();
        avatar.setCharacterStat(new CharacterStat("Leaper", 19212));
        chr.setAvatarData(avatar);
        avatar.getCharacterStat().setPosMap(100000000);
        avatar.getCharacterStat().setPortal(3);
        ChallengerLeap.placeAtLeapWorldStart(chr);
        assertEquals(693100005, avatar.getCharacterStat().getPosMap());
        assertEquals(0, avatar.getCharacterStat().getPortal());
    }

    @Test
    public void theWorldLeapOpensInItsWindowToAWorldOfTheSameType() {
        LocalDateTime open = LocalDateTime.of(2027, 1, 5, 12, 0);
        assertNull(ChallengerLeap.blocker(leap(open, WorldType.Reboot, WorldType.Reboot)));
        assertNull(ChallengerLeap.blocker(leap(open, WorldType.Normal, WorldType.Normal)));
        assertNotNull(ChallengerLeap.blocker(leap(open, WorldType.Normal, WorldType.Reboot)));
        assertNotNull(ChallengerLeap.blocker(leap(LocalDateTime.of(2026, 11, 10, 0, 0), WorldType.Normal, WorldType.Normal)));
        assertNotNull(ChallengerLeap.blocker(new Facts(true, season(), open, ChallengerLeap.NO_LEAP, WorldType.Normal,
                null, false, false, false, false, false, false, false, false)));
        assertNotNull(ChallengerLeap.blocker(new Facts(true, season(), open, 1, WorldType.Normal, WorldType.Normal,
                true, false, false, false, false, false, false, false)));
        assertNotNull(ChallengerLeap.blocker(new Facts(false, season(), open, 1, WorldType.Normal, WorldType.Normal,
                false, false, false, false, false, false, false, false)));
        assertNotNull(ChallengerLeap.blocker(new Facts(true, season(), open, 1, WorldType.Normal, WorldType.Normal,
                false, false, true, false, false, false, false, false)));
    }

    @Test
    public void onlyOneCharacterOfALoginLeapsAndNotIntoAFullWorld() {
        LocalDateTime open = LocalDateTime.of(2027, 1, 5, 12, 0);
        assertEquals("Only one character can leap to Quanah.", ChallengerLeap.blocker(new Facts(true, season(), open,
                1, WorldType.Normal, WorldType.Normal, false, false, false, false, false, false, true, false)));
        assertEquals("You do not have enough character slots in the world you are trying to transfer to. Please get "
                + "more character slots first.", ChallengerLeap.blocker(new Facts(true, season(), open, 1,
                WorldType.Normal, WorldType.Normal, false, false, false, false, false, false, false, true)));
        assertEquals("Another character on your account has already requested a leap.\r\nPlease try again after "
                + "this character's transfer has been completed.", ChallengerLeap.blocker(new Facts(true, season(),
                open, 1, WorldType.Normal, WorldType.Normal, false, false, false, false, false, true, false, false)));
    }
}
