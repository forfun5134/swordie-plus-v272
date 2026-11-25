package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.After;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GMS v272 "Boss Prerequisite Quest Removal" (47132.txt:1504-1506): the bosses before Arcane River, bar Root Abyss and
 * Gollux, ask only for their level. A character with the level and no quests gets through; one under the level doesn't.
 */
public class BossPrereqRemovalV272Test {

    private static final BossCooldown[] PRE_ARCANE = {BossCooldown.VonLeonEasy, BossCooldown.VonLeon,
            BossCooldown.VonLeonHard, BossCooldown.ArkariumEasy, BossCooldown.Arkarium, BossCooldown.MagnusEasy,
            BossCooldown.Magnus, BossCooldown.MagnusHard, BossCooldown.PinkBean, BossCooldown.PinkBeanHard,
            BossCooldown.CygnusEasy, BossCooldown.Cygnus, BossCooldown.OmniCln, BossCooldown.PapulatusEasy,
            BossCooldown.Papulatus, BossCooldown.PapulatusHard};
    private static final BossCooldown[] ROOT_ABYSS = {BossCooldown.Pierre, BossCooldown.PierreHard,
            BossCooldown.VonBon, BossCooldown.VonBonHard, BossCooldown.Queen, BossCooldown.QueenHard,
            BossCooldown.Vellum, BossCooldown.VellumHard};

    @After
    public void clear() {
        FeatureOverrides.clear();
    }

    private static Char noQuestChar(int level) {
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
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(112);
        chars.add(chr);
        return chr;
    }

    @Test
    public void aQualifiedCharacterWithNoQuestsPassesEveryPreArcaneBoss() {
        Char chr = noQuestChar(250);
        assertTrue(BossPrereqModule.needsPrereqs(chr));
        for (BossCooldown bc : PRE_ARCANE) {
            assertEquals(bc.name(), 0, BossPrereqModule.getMissingQuest(chr, bc));
        }
    }

    @Test
    public void rootAbyssStillNeedsItsQuest() {
        Char chr = noQuestChar(250);
        for (BossCooldown bc : ROOT_ABYSS) {
            assertEquals(bc.name(), 30007, BossPrereqModule.getMissingQuest(chr, bc));
        }
    }

    @Test
    public void arcaneRiverAndLaterKeepTheirQuests() {
        Char chr = noQuestChar(250);
        assertEquals(34330, BossPrereqModule.getMissingQuest(chr, BossCooldown.Lucid));
        assertEquals(37871, BossPrereqModule.getMissingQuest(chr, BossCooldown.Will));
    }

    @Test
    public void thePreArcaneQuestsAreFreeButRootAbyssAndArcaneQuestsAreNot() {
        assertTrue(BossPrereqModule.isQuestFreeQuest(38858));
        assertTrue(BossPrereqModule.isQuestFreeQuest(3521));
        assertFalse(BossPrereqModule.isQuestFreeQuest(30007));
        assertFalse(BossPrereqModule.isQuestFreeQuest(34330));
    }

    @Test
    public void anUnderLevelCharacterIsStillRefusedAtTheBossWindow() {
        Char chr = Mockito.mock(Char.class);
        ScriptManagerImpl sm = Mockito.mock(ScriptManagerImpl.class);
        when(chr.getScriptManager()).thenReturn(sm);
        when(chr.getName()).thenReturn("Tester");
        when(chr.getFieldID()).thenReturn(350060300);
        when(chr.getLevel()).thenReturn((short) 99);
        BossUiEntry.press(chr, 10, 1, false, new int[]{350060300, 155});
        verify(chr).chatMessage("You need to be level 155 to enter.");
        verify(sm, never()).checkParty(Mockito.any(), anyInt());
        verify(chr, never()).setBossPractice(anyBoolean());
    }
}
