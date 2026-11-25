package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/** GMS v271 removed the usage requirement of the Pocket Item slot; the gear hints must not name a Charm level. */
public class GuidePocketHintTest {

    @Rule
    public StandInDatabase database = new StandInDatabase();

    @Test
    public void thePocketHintNamesNoCharmRequirement() {
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(230);
        var tip = GuideModule.getTips(chr).stream().filter(t -> t.getTitle().equals("No pocket item")).findFirst();
        assertTrue(tip.isPresent());
        assertFalse(tip.get().getText().contains("Charm"));
    }
}
