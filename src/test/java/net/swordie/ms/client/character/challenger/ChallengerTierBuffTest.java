package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.WzXml;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.w3c.dom.Element;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Challenger World tier passives (Etc.wz UIEvent.img skillData 2506Challengers*). The tier the window shows decides
 * which passive the character holds, without any reward claim, and a tier reached in the field swaps it at once.
 */
public class ChallengerTierBuffTest {

    private static final int SEASON = 4;
    private static final int ACCOUNT = 7;
    private static final int CHALLENGER_WORLD = WorldId.Challenger.getVal();
    private static final int QUANAH_WORLD = WorldId.Quanah.getVal();
    private static final int BEGINNER = 80000545;
    private static final int BRONZE = 80000887;
    private static final int SILVER = 80000888;
    private static final int GOLD = 80000889;
    private static final int PLATINUM = 80000890;
    private static final int EMERALD = 80000891;
    private static final int CHALLENGER = 80000892;
    private static final int QUANAH_SKILL = 80010573;
    private static final int ZAKUM_CHAOS_MISSION = 506123;
    private static final int DEFEAT_ZAKUM_CHAOS = 506083;
    private static final int BRONZE_TIER_QUEST = 103067;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final Map<String, Integer> records = new HashMap<>();
    private AccountLedger oldLedger;
    private MockedStatic<ChallengerSeason> season;
    private MockedStatic<SkillData> skills;
    private MockedStatic<EventGifts> gifts;
    private boolean unreadable;

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @Before
    public void setUp() {
        records.clear();
        oldLedger = ChallengerMissions.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                if (unreadable && key.endsWith(":points")) {
                    return Integer.MAX_VALUE;
                }
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                records.put(accId + ":" + key, amount);
                return true;
            }
        });
        season = mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        LocalDateTime now = ChallengerSeason.nowUtc();
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(1),
                now.plusDays(1), now.minusDays(1), now.plusDays(1), 5, 64));
        skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillDeepCopyById(anyInt())).thenAnswer(call -> {
            Skill skill = new Skill();
            skill.setSkillId(call.getArgument(0));
            skill.setMasterLevel(1);
            skill.setCurrentLevel(1);
            return skill;
        });
        gifts = mockStatic(EventGifts.class);
        FeatureOverrides.setWorld(CHALLENGER_WORLD,
                Map.of(ServerFeatures.Feature.CHALLENGER_WORLD, true));
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
        gifts.close();
        skills.close();
        season.close();
        ChallengerMissions.useLedger(oldLedger);
        questData.close();
    }

    private static String key(String record) {
        return ACCOUNT + ":" + record;
    }

    private static Char characterIn(int worldId) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(new Account(ACCOUNT, worldId));
        chr.setSkills(Set.of());
        chr.setQuestManager(new QuestManager(chr));
        Client client = mock(Client.class);
        when(client.getWorldId()).thenReturn((byte) worldId);
        when(client.getWorld()).thenReturn(new World(WorldId.fromVal(worldId), "Test", 1, "", WorldType.Reboot));
        chr.setClient(client);
        return chr;
    }

    private Char character(int points) {
        records.put(key("s" + SEASON + ":points"), points);
        return characterIn(CHALLENGER_WORLD);
    }

    /** Each tier's passive is the client's own baseSkill, and the server grants exactly that one. */
    @Test
    public void eachTierHoldsTheClientsPassive() {
        Element root = WzXml.root("Etc.wz/UIEvent.img.xml");
        assertEquals(String.valueOf(BEGINNER), WzXml.value(root, "skillData/2506ChallengersBeginner/baseSkill"));
        assertEquals(String.valueOf(BRONZE), WzXml.value(root, "skillData/2506ChallengersBronze/baseSkill"));
        assertEquals(String.valueOf(SILVER), WzXml.value(root, "skillData/2506ChallengersSilver/baseSkill"));
        assertEquals(String.valueOf(GOLD), WzXml.value(root, "skillData/2506ChallengersGold/baseSkill"));
        assertEquals(String.valueOf(PLATINUM), WzXml.value(root, "skillData/2506ChallengersPlatinum/baseSkill"));
        assertEquals(String.valueOf(EMERALD), WzXml.value(root, "skillData/2506ChallengersEmerald/baseSkill"));
        assertEquals(String.valueOf(CHALLENGER), WzXml.value(root, "skillData/2506ChallengersBuff/baseSkill"));

        int[][] tiers = {{0, BEGINNER}, {5000, BRONZE}, {10000, SILVER}, {15000, GOLD}, {20000, PLATINUM},
                {30000, EMERALD}, {40000, CHALLENGER}, {90000, CHALLENGER}};
        for (int[] tier : tiers) {
            Char chr = character(tier[0]);
            ChallengerWorld.syncWorldPassive(chr);
            assertTrue("points " + tier[0] + " hold " + tier[1], chr.hasSkill(tier[1]));
            assertEquals("points " + tier[0] + " hold only their tier's passive", 1, chr.getSkills().size());
        }
    }

    /** The reported case: Platinum points, a stored Beginner passive from the old server. */
    @Test
    public void aStoredBeginnerPassiveIsReplacedByTheTier() {
        Char chr = character(29000);
        chr.addSkill(BEGINNER, 1, 1);
        ChallengerWorld.syncWorldPassive(chr);
        assertTrue(chr.hasSkill(PLATINUM));
        assertFalse(chr.hasSkill(BEGINNER));
    }

    @Test
    public void aLeapToQuanahTakesTheTierPassiveAway() {
        Char chr = characterIn(QUANAH_WORLD);
        chr.addSkill(PLATINUM, 1, 1);
        ChallengerWorld.syncWorldPassive(chr);
        assertFalse(chr.hasSkill(PLATINUM));
        assertTrue(chr.hasSkill(QUANAH_SKILL));
    }

    @Test
    public void anUnreadablePointsRecordKeepsTheHeldPassive() {
        Char chr = character(0);
        chr.addSkill(PLATINUM, 1, 1);
        unreadable = true;
        ChallengerWorld.syncWorldPassive(chr);
        assertTrue(chr.hasSkill(PLATINUM));
        assertFalse(chr.hasSkill(BEGINNER));
    }

    /** A tier reached in the field swaps the passive at once, and the client is told. */
    @Test
    public void reachingBronzeSwapsThePassiveInTheField() {
        Char chr = character(4900);
        QuestManager qm = new QuestManager(chr);
        qm.getQuests().put(DEFEAT_ZAKUM_CHAOS, new Quest(DEFEAT_ZAKUM_CHAOS, QuestStatus.Completed));
        qm.getQuests().put(BRONZE_TIER_QUEST, new Quest(BRONZE_TIER_QUEST, QuestStatus.Completed));
        chr.setQuestManager(qm);
        chr.addSkill(BEGINNER, 1, 1);
        chr.setField(mock(Field.class));
        Client client = chr.getClient();

        assertTrue(ChallengerMissions.claim(chr, ZAKUM_CHAOS_MISSION));
        assertTrue(chr.hasSkill(BRONZE));
        assertFalse(chr.hasSkill(BEGINNER));
        verify(client, atLeastOnce()).write(argThat(
                (Packet packet) -> packet.getHeader() == OutHeader.CHANGE_SKILL_RECORD_RESULT.getValue()));
    }
}
