package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.BossHpCuts;
import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.field.instance.instancehelper.boss.KaiInstanceHelper;
import org.junit.After;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Kai's v272 return: Normal only, level 235, 10 deaths, HP cut 90.4%, no item or meso reward, no crystal. */
public class KaiV272ReturnTest {

    @After
    public void clear() {
        FeatureOverrides.clear();
    }

    private static String script() throws Exception {
        return Files.readString(Path.of("scripts/npc/Chrono_enter.py"));
    }

    @Test
    public void theMenuOffersNormalOnly() throws Exception {
        assertEquals(1, BossConstants.KAI_OPEN_MODES);
        assertEquals("Normal", BossConstants.KAI_MODE_NAMES[0]);
        String s = script();
        assertTrue(s.contains("range(BossConstants.KAI_OPEN_MODES)"));
        assertTrue(s.contains("0 <= sel < BossConstants.KAI_OPEN_MODES"));
        assertFalse(s.contains("range(len(names))"));
    }

    @Test
    public void entryIsLevel235() {
        assertEquals(235, BossConstants.KAI_REQ_LEVEL[0]);
    }

    @Test
    public void tenDeathsAreAllowed() throws Exception {
        assertEquals(10, BossConstants.KAI_DEATH_COUNT);
        assertTrue(script().contains("setNextInstanceDeathCount(BossConstants.KAI_DEATH_COUNT)"));
    }

    @Test
    public void normalHpIsTheOldNumberLess90Point4Percent() {
        assertEquals(6_048_000_000_000L, BossConstants.KAI_HP[0]);
        assertEquals(BossHpCuts.cut("Kai", "Normal", 63_000_000_000_000L), BossConstants.KAI_HP[0]);
    }

    @Test
    public void theClearPaysNoItemsOrMesos() {
        for (var f : BossConstants.class.getFields()) {
            assertFalse(f.getName(), f.getName().startsWith("KAI_REWARD"));
        }
        for (var m : KaiInstanceHelper.class.getDeclaredMethods()) {
            assertFalse(m.getName(), m.getName().equals("onMobDeath"));
        }
    }

    @Test
    public void aKaiClearIsNoWeeklyCrystal() throws Exception {
        String kinds = Files.readString(Path.of("resources/data/heroic-crystal-kinds.tsv"));
        assertFalse(kinds.contains("	Kai	"));
        assertEquals(0, BossLootConstants.getPowerCrystalMesoByTemplateId(BossConstants.KAI_BASE[0] + BossConstants.KAI_CHEST));
    }

    @Test
    public void aZeroNeedsItsStoryForKai() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, false,
                Feature.BOSS_UI_IGNORE_QUESTS, false));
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
        chr.getAvatarData().getCharacterStat().setLevel(250);
        chr.getAvatarData().getCharacterStat().setJob(10112);
        chars.add(chr);
        assertEquals(BossPrereqModule.ZERO_STORY, BossPrereqModule.getMissingQuest(chr, BossCooldown.Kai));
        chr.getQuestManager().getQuests().put(BossPrereqModule.ZERO_STORY,
                new Quest(BossPrereqModule.ZERO_STORY, QuestStatus.Completed));
        // BossParty 36's allowedCondition: a Zero also needs quest 40914 (the end of Act 2) completed
        assertEquals(40914, BossPrereqModule.getMissingQuest(chr, BossCooldown.Kai));
        assertNotEquals("other bosses ask only for 40905", 40914, BossPrereqModule.getMissingQuest(chr, BossCooldown.Lucid));
        chr.getQuestManager().getQuests().put(40914, new Quest(40914, QuestStatus.Completed));
        assertEquals(0, BossPrereqModule.getMissingQuest(chr, BossCooldown.Kai));
    }
}
