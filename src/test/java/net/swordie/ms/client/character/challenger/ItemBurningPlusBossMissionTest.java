package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.swordie.ms.loaders.QuestData;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyInt;

/** Item Burning Plus boss missions: only the kill that ends the stage's fight, made alone, completes its boss quest. */
public class ItemBurningPlusBossMissionTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final int LOTUS = 0;
    private static final int WILL_EASY = 2;
    private static final int KAI = 3;
    private static final int SLIME_CHAOS = 8;
    private static final int MAYRIN = 10;
    private static final int KAI_NORMAL_CHEST = BossConstants.KAI_BASE[0] + BossConstants.KAI_CHEST;
    private static final int KAI_HARD_CHEST = BossConstants.KAI_BASE[1] + BossConstants.KAI_CHEST;
    /** Etc.wz BossParty.img 40 recordInfo/clear: the Lv. 270 relic is Normal's, the Lv. 280 one Hard's (Mob.wz level). */
    private static final int MAYRIN_NORMAL_RELIC = 8882110;
    private static final int MAYRIN_HARD_RELIC = 8882210;

    private AccountLedger old;
    private MockedStatic<ChallengerWorld> world;
    private Field field;
    private Char chr;

    @Before
    public void setUp() {
        old = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return 1;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return true;
            }
        });
        world = mockStatic(ChallengerWorld.class);
        world.when(() -> ChallengerWorld.isChallenger(any(Char.class))).thenReturn(true);
        field = mock(Field.class);
        chr = character(13115878);
        for (ItemBurningPlus.Step step : ItemBurningPlus.steps()) {
            chr.getQuestManager().addCustomQuest(new Quest(step.bossQuest(), QuestStatus.NotStarted));
        }
    }

    private Char character(int id) {
        Char c = new Char();
        c.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(260);
        c.getAvatarData().setCharacterStat(cs);
        c.setId(id);
        c.setAccount(new Account(7, 52));
        c.setQuestManager(new QuestManager(c));
        c.setField(field);
        return c;
    }

    @After
    public void tearDown() {
        world.close();
        ItemBurningPlus.useLedger(old);
    }

    private void kill(int templateId, Char... fighters) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getTemplateId()).thenReturn(templateId);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        for (Char fighter : fighters) {
            damage.put(fighter, 1_000L);
        }
        when(mob.getDamageDone()).thenReturn(damage);
        ItemBurningPlus.onMobKilled(mob);
    }

    private boolean done(int step) {
        return chr.getQuestManager().hasQuestCompleted(ItemBurningPlus.step(step).bossQuest());
    }

    /** Every stage names a boss and difficulty whose fight a clear monster ends. */
    @Test
    public void everyStageMonsterEndsItsFight() {
        Set<String> clears = BossFirstClearModule.clearKeys();
        for (ItemBurningPlus.Step step : ItemBurningPlus.steps()) {
            assertTrue(step.boss(), clears.contains(step.clear()));
        }
    }

    @Test
    public void theClearMadeAloneCompletesItsStage() {
        kill(KAI_NORMAL_CHEST, chr);
        assertTrue(done(KAI));
        assertFalse(done(LOTUS));
        kill(BossConstants.lotusV265Core(0), chr);
        assertTrue(done(LOTUS));
    }

    /** The Chaos Slime's body dies before its chest: the fight isn't over, so the mission waits for the chest. */
    @Test
    public void aBodyBeforeTheChestDoesNotCompleteTheMission() {
        kill(BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_MOB, chr);
        assertFalse(done(SLIME_CHAOS));
        kill(BossConstants.GUARDIAN_ANGEL_SLIME_CHAOS_CHEST, chr);
        assertTrue(done(SLIME_CHAOS));
    }

    /** Will's phase dummies and other non-clear monsters of the fight count for nothing. */
    @Test
    public void aHelperDeathDoesNotCompleteTheMission() {
        kill(BossConstants.EASY_WILL_P3_DUMMY_1, chr);
        assertFalse(done(WILL_EASY));
    }

    @Test
    public void aClearWithTwoFightersDoesNotCount() {
        kill(KAI_NORMAL_CHEST, chr, character(13115879));
        assertFalse(done(KAI));
    }

    /** Kai and Mayrin share a cooldown across difficulties, but a Hard clear isn't the Normal stage's. */
    @Test
    public void aHardClearDoesNotCompleteTheNormalStage() {
        kill(KAI_HARD_CHEST, chr);
        kill(MAYRIN_HARD_RELIC, chr);
        assertFalse(done(KAI));
        assertFalse(done(MAYRIN));
    }

    @Test
    public void aPracticeClearDoesNotCount() {
        chr.setBossPractice(true);
        kill(KAI_NORMAL_CHEST, chr);
        assertFalse(done(KAI));
    }

    /** Mayrin's clear monster is only in the boss window's clear list (no boss clear NX); it counts all the same. */
    @Test
    public void theNormalRelicCompletesMayrin() {
        kill(MAYRIN_NORMAL_RELIC, chr);
        assertTrue(done(MAYRIN));
    }
}
