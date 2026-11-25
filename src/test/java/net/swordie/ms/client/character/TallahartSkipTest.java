package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Tallahart's story skip is a custom extra (GMS's v267 skip leaves it out): offered only while the world's
 * boss_ui_ignore_quests is on. The other Grandis areas don't depend on it.
 */
public class TallahartSkipTest {
    private static final int HERO = 112;

    @After
    public void clear() {
        FeatureOverrides.clear();
    }

    private static Char character(boolean bossUiIgnoreQuests) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false,
                Feature.BOSS_UI_IGNORE_QUESTS, bossUiIgnoreQuests));
        Set<Char> chars = new HashSet<>();
        Account acc = new Account(7, WorldId.Bera.getVal()) {
            @Override
            public Set<Char> getCharacters() {
                return chars;
            }
        };
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(acc);
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(300);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        chars.add(chr);
        return chr;
    }

    private static ArcaneRiverSkipModule.Area area(String name) {
        return ArcaneRiverSkipModule.GRANDIS_AREAS.stream().filter(a -> a.getName().equals(name)).findFirst().get();
    }

    @Test
    public void offTallahartCannotBeSkipped() {
        Char chr = character(false);
        assertFalse(ArcaneRiverSkipModule.hasStoryLeft(chr, area("Tallahart")));
        assertTrue(ArcaneRiverSkipModule.getSkippable(chr, area("Tallahart")).isEmpty());
    }

    @Test
    public void onTallahartCanBeSkipped() {
        assertTrue(ArcaneRiverSkipModule.hasStoryLeft(character(true), area("Tallahart")));
    }

    @Test
    public void cerniumIsTheSameEitherWay() {
        assertTrue(ArcaneRiverSkipModule.hasStoryLeft(character(false), area("Cernium")));
        assertTrue(ArcaneRiverSkipModule.hasStoryLeft(character(true), area("Cernium")));
    }

    /** needs the quest data: the quests' own level requirements are read from it */
    @Test
    public void withTheGameDataTheSkipListFollowsTheSetting() {
        GameDataAssume.wz();
        assertTrue(ArcaneRiverSkipModule.getSkippable(character(false), area("Tallahart")).isEmpty());
        assertFalse(ArcaneRiverSkipModule.getSkippable(character(true), area("Tallahart")).isEmpty());
        assertFalse(ArcaneRiverSkipModule.getSkippable(character(false), area("Cernium")).isEmpty());
    }
}
