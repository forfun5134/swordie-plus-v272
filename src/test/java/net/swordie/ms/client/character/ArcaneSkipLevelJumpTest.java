package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** Spiegelmann's story skip offers when one EXP gain crosses several area levels (Hyper Burning MAX at 200x EXP). */
public class ArcaneSkipLevelJumpTest {
    private static final int HERO = 112;

    private final Map<Integer, QuestInfo> savedQuests = new HashMap<>();

    @Before
    public void arcaneSkipIsOn() {
        for (ArcaneRiverSkipModule.Area area : ArcaneRiverSkipModule.AREAS) {
            for (int q : area.getQuests()) {
                seedQuest(q);
            }
        }
        seedQuest(QuestConstants.FIFTH_JOB_QUEST);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false,
                Feature.ARCANE_SKIP, true));
    }

    private void seedQuest(int questId) {
        if (questId == 0 || savedQuests.containsKey(questId)) {
            return;
        }
        QuestInfo info = new QuestInfo();
        info.setQuestID(questId);
        savedQuests.put(questId, QuestData.getBaseQuests().put(questId, info));
    }

    @After
    public void clear() {
        FeatureOverrides.clear();
        savedQuests.forEach((id, old) -> {
            if (old == null) {
                QuestData.getBaseQuests().remove(id);
            } else {
                QuestData.getBaseQuests().put(id, old);
            }
        });
    }

    private static Char onVanishingJourney(int level) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(new Account(7, WorldId.Bera.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        put(chr, QuestConstants.FIFTH_JOB_QUEST, QuestStatus.Completed);
        put(chr, ArcaneRiverSkipModule.AREAS.get(0).getQuests()[0], QuestStatus.Started);
        return chr;
    }

    private static void put(Char chr, int questId, QuestStatus status) {
        chr.getQuestManager().getQuests().put(questId, new Quest(questId, status));
    }

    private static String offered(Char chr) {
        String record = chr.getQuestManager().getHiddenRecord(GameConstants.ARCANE_SKIP_PROMPT_QR);
        return record == null ? "" : record;
    }

    private static int level(int area) {
        return ArcaneRiverSkipModule.AREAS.get(area).getLevel();
    }

    private static String name(int area) {
        return ArcaneRiverSkipModule.AREAS.get(area).getName();
    }

    @Test
    public void aSevenLevelJumpAcrossAnAreaLevelGetsItsOffer() {
        int lv = level(1);
        Char chr = onVanishingJourney(lv - 2);
        ArcaneRiverSkipModule.onLevelUp(chr, lv - 2, lv + 5);
        assertEquals("1", offered(chr));
        assertEquals(List.of(name(1)), ArcaneRiverSkipModule.waitingOffers(chr));
    }

    @Test
    public void oneGainAcrossTwoAreaLevelsQueuesBothOffersInOrder() {
        Char chr = onVanishingJourney(level(1) - 1);
        ArcaneRiverSkipModule.onLevelUp(chr, level(1) - 1, level(2) + 2);
        assertEquals("1,2", offered(chr));
        assertEquals(List.of(name(1), name(2)), ArcaneRiverSkipModule.waitingOffers(chr));
    }

    @Test
    public void aSecondGainWhileTheFirstOfferWaitsIsQueuedNotDropped() {
        Char chr = onVanishingJourney(level(1) - 1);
        ArcaneRiverSkipModule.onLevelUp(chr, level(1) - 1, level(1) + 4);
        ArcaneRiverSkipModule.onLevelUp(chr, level(1) + 4, level(2) + 4);
        assertEquals(List.of(name(1), name(2)), ArcaneRiverSkipModule.waitingOffers(chr));
    }

    @Test
    public void theHighestAreaReachedIsStillOfferedOnceWithoutCrossing() {
        Char chr = onVanishingJourney(level(2) + 1);
        ArcaneRiverSkipModule.onLevelUp(chr, level(2) + 1, level(2) + 2);
        assertEquals(List.of(name(2)), ArcaneRiverSkipModule.waitingOffers(chr));
        ArcaneRiverSkipModule.onLevelUp(chr, level(2) + 2, level(2) + 3);
        assertEquals("2", offered(chr));
    }
}
