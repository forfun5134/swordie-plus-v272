package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** Challenger boss missions: only the kill that ends the fight, at the mission's difficulty, made alone outside practice. */
public class ChallengerMissionsBossClearTest {

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;
    private static final int ZAKUM_CHAOS_MISSION = 506123;
    private static final int DEFEAT_ZAKUM_CHAOS = 506083;
    private static final int LOTUS_NORMAL_MISSION = 506130;
    private static final int SLIME_CHAOS_MISSION = 506145;
    private static final int WILL_EASY_MISSION = 506134;
    private static final int KAI_NORMAL_MISSION = 506143;
    private static final int MAYRIN_NORMAL_MISSION = 506149;
    private static final int MAYRIN_HARD_MISSION = 506155;
    private static final int LOTUS_HARD_MISSION = 506139;
    /** Chaos Zakum's arms die before its body (GMS gms-1115-v272-bowmaster 1355 15:13:43-15:13:50), and count for nothing. */
    private static final int CHAOS_ZAKUM_ARM = 8800103;
    private static final int CHAOS_ZAKUM_BODY = 8800102;
    private static final int KAI_NORMAL_CHEST = BossConstants.KAI_BASE[0] + BossConstants.KAI_CHEST;
    private static final int KAI_HARD_CHEST = BossConstants.KAI_BASE[1] + BossConstants.KAI_CHEST;
    private static final int MAYRIN_NORMAL_RELIC = 8882110;
    private static final int MAYRIN_HARD_RELIC = 8882210;

    private final Map<String, Integer> records = new HashMap<>();
    private final Set<Integer> defeated = new HashSet<>();
    private AccountLedger old;
    private MockedStatic<ChallengerWorld> world;
    private MockedStatic<ChallengerSeason> season;
    private MockedStatic<EventGifts> gifts;
    private Field field;
    private Char chr;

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
        world.when(() -> ChallengerWorld.isChallenger(any(FeatureValues.class))).thenReturn(true);
        season = mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        LocalDateTime now = ChallengerSeason.nowUtc();
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, now.minusDays(1), now.plusDays(1),
                now.minusDays(1), now.plusDays(1), 5, 64));
        gifts = mockStatic(EventGifts.class);
        field = mock(Field.class);
        chr = character(13115878);
    }

    private Char character(int id) {
        Char c = new Char();
        c.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(285);
        c.getAvatarData().setCharacterStat(cs);
        c.setId(id);
        c.setAccount(new Account(ACCOUNT, 52));
        QuestManager qm = mock(QuestManager.class);
        when(qm.hasQuestInProgress(anyInt())).thenReturn(true);
        when(qm.getQuestById(anyInt())).thenAnswer(call -> new Quest(call.getArgument(0), QuestStatus.Started));
        when(qm.completeQuestSilently(anyInt())).thenAnswer(call -> defeated.add(call.getArgument(0)));
        c.setQuestManager(qm);
        c.setField(field);
        return c;
    }

    @After
    public void tearDown() {
        gifts.close();
        season.close();
        world.close();
        ChallengerMissions.useLedger(old);
    }

    private void kill(int templateId, Char... fighters) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getTemplateId()).thenReturn(templateId);
        when(mob.getLevel()).thenReturn(1);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        for (Char fighter : fighters) {
            damage.put(fighter, 1_000L);
        }
        when(mob.getDamageDone()).thenReturn(damage);
        ChallengerMissions.onMobKilled(mob);
    }

    private boolean done(int missionQuest) {
        return defeated.contains(ChallengerMissions.bossClaim(missionQuest).done());
    }

    @Test
    public void aBodyOrArmBeforeTheClearDoesNotCount() {
        kill(CHAOS_ZAKUM_ARM, chr);
        assertFalse(done(ZAKUM_CHAOS_MISSION));
        kill(BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_MOB, chr);
        assertFalse(done(SLIME_CHAOS_MISSION));
        kill(BossConstants.LOTUS_V265_MOB_BASE[0], chr);
        assertFalse(done(LOTUS_NORMAL_MISSION));
        kill(BossConstants.EASY_WILL_P3_DUMMY_1, chr);
        assertFalse(done(WILL_EASY_MISSION));
    }

    /** GMS gms-1115-v272-bowmaster 1355 15:15:51.493: the Chaos Zakum body's death completes 506083 at once. */
    @Test
    public void theClearCounts() {
        kill(CHAOS_ZAKUM_BODY, chr);
        assertTrue(defeated.contains(DEFEAT_ZAKUM_CHAOS));
        assertTrue("the reward waits for the claim", records.isEmpty());
        kill(BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST, chr);
        assertTrue(done(SLIME_CHAOS_MISSION));
        kill(BossConstants.lotusV265Core(0), chr);
        assertTrue(done(LOTUS_NORMAL_MISSION));
        kill(MAYRIN_NORMAL_RELIC, chr);
        assertTrue(done(MAYRIN_NORMAL_MISSION));
        assertFalse(done(MAYRIN_HARD_MISSION));
    }

    @Test
    public void aHardClearDoesNotCountForTheNormalMission() {
        kill(KAI_HARD_CHEST, chr);
        kill(MAYRIN_HARD_RELIC, chr);
        kill(BossConstants.lotusV265Core(1), chr);
        assertFalse(done(KAI_NORMAL_MISSION));
        assertFalse(done(MAYRIN_NORMAL_MISSION));
        assertFalse(done(LOTUS_NORMAL_MISSION));
        assertTrue(done(MAYRIN_HARD_MISSION));
        assertTrue(done(LOTUS_HARD_MISSION));
    }

    @Test
    public void aNormalClearDoesNotCountForTheHardMission() {
        kill(MAYRIN_NORMAL_RELIC, chr);
        kill(BossConstants.lotusV265Core(0), chr);
        assertFalse(done(MAYRIN_HARD_MISSION));
        assertFalse(done(LOTUS_HARD_MISSION));
    }

    @Test
    public void anExtremeLotusClearCountsForTheHardMission() {
        kill(BossConstants.lotusV265Core(2), chr);
        assertTrue(done(LOTUS_HARD_MISSION));
    }

    @Test
    public void aPracticeClearDoesNotCount() {
        chr.setBossPractice(true);
        kill(KAI_NORMAL_CHEST, chr);
        kill(CHAOS_ZAKUM_BODY, chr);
        assertFalse(done(KAI_NORMAL_MISSION));
        assertFalse(done(ZAKUM_CHAOS_MISSION));
    }

    @Test
    public void aClearWithTwoFightersDoesNotCount() {
        kill(KAI_NORMAL_CHEST, chr, character(13115879));
        assertFalse(done(KAI_NORMAL_MISSION));
    }
}
