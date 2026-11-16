package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertNull;

/** GMS v272 has no Charm level on the pocket slot: its client sends the equip at Charm 6. */
public class PocketSlotTest {

    private static final int PINK_HOLY_CUP = 1162092;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    @Test
    public void aPocketItemNeedsNoCharm() {
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(215);
        chr.setStat(Stat.charmEXP, 0);
        Equip cup = new Equip();
        cup.setType(Item.Type.EQUIP);
        cup.setItemId(PINK_HOLY_CUP);
        assertNull(chr.getEquipRequirementFailure(cup, null, BodyPart.PocketItem.getVal()));
    }
}
