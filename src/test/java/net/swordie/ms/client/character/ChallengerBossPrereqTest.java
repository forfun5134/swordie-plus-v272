package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GMS v272 lets a Challenger World character Move to Boss and enter without the bosses' story quests: a character
 * without [Heliseum] The Final Battle (38858) went to Magnus through the boss window and fought him
 * (gms-1111-v272-1111-night 2356 Channel 1 24:26:52.705, 24:27:32.819).
 */
public class ChallengerBossPrereqTest {

    private static final int HELISEUM_FINAL_BATTLE = 38858;
    private static final int URSUS_QUEST = 33565;
    private static final int RANMARU_QUEST = 65851;

    @After
    public void clear() {
        FeatureOverrides.clear();
    }

    private static Char classicCharacter(WorldId world, boolean challenger) {
        FeatureOverrides.setWorld(world.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, challenger,
                Feature.NEW_PLAYER_MODE, "classic", Feature.BOSS_UI_IGNORE_QUESTS, false));
        Set<Char> chars = new HashSet<>();
        Account acc = new Account(7, world.getVal()) {
            @Override
            public Set<Char> getCharacters() {
                return chars;
            }
        };
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.getAvatarData().getCharacterStat().setJob(112);
        chars.add(chr);
        return chr;
    }

    @Test
    public void aClassicCharacterElsewhereStillNeedsTheStoryQuest() {
        Char chr = classicCharacter(WorldId.Bera, false);
        assertEquals(HELISEUM_FINAL_BATTLE, BossPrereqModule.getMissingQuest(chr, BossCooldown.Magnus));
        assertFalse(BossUiAccess.isBypassOn(chr));
    }

    @Test
    public void aChallengerNeedsNoStoryQuestAtTheEntryOrInTheBossWindow() {
        GameDataAssume.wz();
        Char chr = classicCharacter(WorldId.Challenger, true);
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Magnus));
        assertTrue(BossUiAccess.isBypassOn(chr));
        assertTrue(BossUiAccess.getQuestsToShowCompleted(chr).contains(HELISEUM_FINAL_BATTLE));
    }

    @Test
    public void theBossWindowAsksForTheQuestsOfItsV272Data() {
        GameDataAssume.wz();
        Map<Integer, Integer> quests = BossUiAccess.getRequiredQuests();
        assertEquals(Integer.valueOf(115), quests.get(HELISEUM_FINAL_BATTLE));
        assertFalse("Ursus asks for no quest in v272", quests.containsKey(URSUS_QUEST));
        assertFalse("Ranmaru asks for no quest in v272", quests.containsKey(RANMARU_QUEST));
    }
}
