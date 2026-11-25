package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

/** Combo Orb toggle: the 272 client hides the orbs while ComboCounter's x is 1 (0x1455cedc0, 0x14560d600). */
public class HeroOrbEffectTest {

    private static Quest toggles(String key) {
        Quest quest = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
        if (key != null) {
            quest.setProperty(key, 1);
        }
        return quest;
    }

    @Test
    public void orbsShowByDefault() {
        Assert.assertEquals(0, Hero.orbEffectOption(null));
        Assert.assertEquals(0, Hero.orbEffectOption(toggles(null)));
    }

    @Test
    public void rightClickHidesThem() {
        Assert.assertEquals(1, Hero.orbEffectOption(toggles(String.valueOf(Hero.COMBO_ATTACK))));
    }

    @Test
    public void otherTogglesLeaveThemShown() {
        Assert.assertEquals(0, Hero.orbEffectOption(toggles("4001003")));
    }
}
