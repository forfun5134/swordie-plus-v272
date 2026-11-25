package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.constants.QuestConstants;
import org.junit.Assert;
import org.junit.Test;

/** the Combo Orb effect follows the right-click toggle's own key in quest-ex 1544, not the record being empty. */
public class HeroComboOrbToggleTest {

    private static Quest toggles(String qr) {
        Quest q = new Quest(QuestConstants.SKILL_COMMAND_LOCK_QUEST_ID_2, QuestStatus.Started);
        q.setQrValue(qr);
        return q;
    }

    @Test
    public void shownWithNoRecordOrAnEmptyOne() {
        Assert.assertTrue(Hero.orbEffectShown(null));
        Assert.assertTrue(Hero.orbEffectShown(toggles("")));
    }

    @Test
    public void otherTogglesDoNotChangeIt() {
        Assert.assertTrue(Hero.orbEffectShown(toggles("3001007=1;400001036=1")));
    }

    @Test
    public void hiddenWhileTheOrbToggleIsOn() {
        Assert.assertFalse(Hero.orbEffectShown(toggles("3001007=1;1100013=1")));
    }
}
