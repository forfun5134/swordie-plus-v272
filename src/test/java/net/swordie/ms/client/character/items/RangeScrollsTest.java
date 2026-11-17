package net.swordie.ms.client.character.items;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.EquipBaseStat;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** Range scrolls from resources/data/range-scrolls.tsv and their GMS odds (docs/range-scrolls.md). */
public class RangeScrollsTest {

    private static final int X_ARMOR_ATT = 2616061;
    private static final int V_TWO_HANDED_MATT = 2612075;
    private static final int X_PET_ATT = 2048817;
    private static final int PRIME_ARMOR = 2616057;
    private static final int MAGICAL_ONE_HANDED_ATT = 2046991;
    private static final int MAGICAL_TWO_HANDED_MATT = 2612102;
    private static final int NINTH_ANNIVERSARY_ACCESSORY = 2046875;
    private static final int HEART_NECKLACE_BOOST_20 = 2041236;
    private static final int GOLDEN_FLOWER_ACCESSORY_MATT = 2615036;
    private static final List<Integer> MAGICAL_WEAPON_CHANCES = List.of(50, 40, 10);

    @Test
    public void xAndVScrollsHaveTheirDescribedRange() {
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iPAD, 5, 7)),
                RangeScrolls.getRanges(X_ARMOR_ATT));
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iMAD, 11, 13)),
                RangeScrolls.getRanges(V_TWO_HANDED_MATT));
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iPAD, 5, 7)),
                RangeScrolls.getRanges(X_PET_ATT));
        Assert.assertTrue(RangeScrolls.getRanges(PRIME_ARMOR).isEmpty());
    }

    @Test
    public void descriptionOnlyRangesAreListed() {
        // String.wz autodesc: Magical "Attack Power +9 to +11", 9th Anniversary STR/INT/DEX/LUK +5 to +6
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iPAD, 9, 11,
                MAGICAL_WEAPON_CHANCES)), RangeScrolls.getRanges(MAGICAL_ONE_HANDED_ATT));
        Assert.assertEquals(4, RangeScrolls.getRanges(NINTH_ANNIVERSARY_ACCESSORY).size());
    }

    @Test
    public void v272OnlyRangesAreListed() {
        // String.wz autodesc: Heart Necklace "Weapon/Magic ATT: +3 to +7", Golden Flower "Magic Attack: +1 to +3"
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iPAD, 3, 7),
                new RangeScrolls.Range(EquipBaseStat.iMAD, 3, 7)), RangeScrolls.getRanges(HEART_NECKLACE_BOOST_20));
        Assert.assertEquals(List.of(new RangeScrolls.Range(EquipBaseStat.iMAD, 1, 3)),
                RangeScrolls.getRanges(GOLDEN_FLOWER_ACCESSORY_MATT));
    }

    @Test
    public void widerRangesRollEveryValueEqually() {
        RangeScrolls.Range range = new RangeScrolls.Range(EquipBaseStat.iPAD, 3, 7);
        Assert.assertEquals(3, RangeScrolls.roll(range, n -> {
            Assert.assertEquals(5, n);
            return 0;
        }));
        Assert.assertEquals(7, RangeScrolls.roll(range, n -> n - 1));
    }

    @Test
    public void threeValuesRoll85Then10Then5() {
        RangeScrolls.Range range = new RangeScrolls.Range(EquipBaseStat.iPAD, 11, 13);
        Assert.assertEquals(11, RangeScrolls.roll(range, n -> 0));
        Assert.assertEquals(11, RangeScrolls.roll(range, n -> 84));
        Assert.assertEquals(12, RangeScrolls.roll(range, n -> 85));
        Assert.assertEquals(12, RangeScrolls.roll(range, n -> 94));
        Assert.assertEquals(13, RangeScrolls.roll(range, n -> 95));
        Assert.assertEquals(13, RangeScrolls.roll(range, n -> 99));
    }

    @Test
    public void magicalWeaponRolls50Then40Then10() {
        RangeScrolls.Range range = RangeScrolls.getRanges(MAGICAL_TWO_HANDED_MATT).get(0);
        Assert.assertEquals(9, RangeScrolls.roll(range, n -> 0));
        Assert.assertEquals(9, RangeScrolls.roll(range, n -> 49));
        Assert.assertEquals(10, RangeScrolls.roll(range, n -> 50));
        Assert.assertEquals(10, RangeScrolls.roll(range, n -> 89));
        Assert.assertEquals(11, RangeScrolls.roll(range, n -> 90));
        Assert.assertEquals(11, RangeScrolls.roll(range, n -> 99));
    }

    @Test
    public void twoValuesRoll85Then15() {
        RangeScrolls.Range range = new RangeScrolls.Range(EquipBaseStat.iPAD, 4, 5);
        Assert.assertEquals(4, RangeScrolls.roll(range, n -> 84));
        Assert.assertEquals(5, RangeScrolls.roll(range, n -> 85));
        Assert.assertEquals(5, RangeScrolls.roll(range, n -> 99));
    }

    @Test
    public void rollAsksForAPercent() {
        RangeScrolls.Range range = new RangeScrolls.Range(EquipBaseStat.iPAD, 5, 7);
        RangeScrolls.roll(range, n -> {
            Assert.assertEquals(RangeScrolls.CHANCE_TOTAL, n);
            return 0;
        });
    }

    @Test
    public void chaosScalesOnlyHpAndMp() {
        Assert.assertEquals(ItemConstants.CHAOS_HP_MP_SCALE, ItemConstants.chaosStatScale(EquipBaseStat.iMaxHP));
        Assert.assertEquals(ItemConstants.CHAOS_HP_MP_SCALE, ItemConstants.chaosStatScale(EquipBaseStat.iMaxMP));
        Assert.assertEquals(1, ItemConstants.chaosStatScale(EquipBaseStat.iStr));
        Assert.assertEquals(1, ItemConstants.chaosStatScale(EquipBaseStat.iPAD));
    }
}
