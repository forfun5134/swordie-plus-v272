package net.swordie.ms.client.character.items;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.Assert;
import org.junit.Test;

/**
 * New potential always has three lines, as on GMS since v267: a drop, a potential scroll and a cube reroll all give
 * the third line every time.
 */
public class PotentialLinesTest {

    private static final int SWORD = 1302000;
    private static final short UPGRADE_SLOTS = 7;
    private static final int LINES = 3;
    private static final int ROLLS = 500;

    private static Equip sword() {
        EquipItemInfo info = new EquipItemInfo();
        info.setTuc(UPGRADE_SLOTS);
        Equip equip = new Equip() {
            @Override
            public EquipItemInfo getInfo() {
                return info;
            }
        };
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(SWORD);
        return equip;
    }

    private static int baseLines(Equip equip) {
        int n = 0;
        for (int i = 0; i < LINES; i++) {
            n += equip.getOptionBase(i) != 0 ? 1 : 0;
        }
        return n;
    }

    private static int bonusLines(Equip equip) {
        int n = 0;
        for (int i = 0; i < LINES; i++) {
            n += equip.getOptionBonus(i) != 0 ? 1 : 0;
        }
        return n;
    }

    @Test
    public void dropsAndScrollsAlwaysGetThreeLines() {
        for (int i = 0; i < ROLLS; i++) {
            Equip equip = sword();
            equip.setHiddenOptionBase(ItemGrade.HiddenRare.getVal(), ItemConstants.getThirdLineChance());
            Assert.assertEquals(LINES, baseLines(equip));
        }
    }

    @Test
    public void cubesAlwaysGiveThreeLines() {
        for (int i = 0; i < ROLLS; i++) {
            Equip equip = sword();
            equip.setHiddenOptionBase(ItemGrade.HiddenEpic.getVal(), ItemConstants.getCubeThirdLineChance());
            equip.setHiddenOptionBonus(ItemGrade.HiddenEpic.getVal(), ItemConstants.getCubeThirdLineChance());
            Assert.assertEquals(LINES, baseLines(equip));
            Assert.assertEquals(LINES, bonusLines(equip));
        }
    }
}
