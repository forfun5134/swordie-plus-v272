package net.swordie.ms.constants;

import net.swordie.ms.client.character.items.BodyPart;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** Equip positions against the client's slot table (item type to position, Android 1200-1213, Zero Beta 1500-1513, Zero secondary 62). */
public class EquipSlotPositionsTest {

    private static final int HOURGLASS = 1723700;
    private static final int CASH_RING = 1112000;
    private static final int CASH_EYE = 1022000;
    private static final int CASH_EARRING = 1032000;
    private static final int SWORD = 1302000;
    private static final int OTHER_ASTRA_SECONDARY = 1722000;

    private static List<Integer> positions(int itemId) {
        return ItemConstants.getBodyPartArrayFromItem(itemId, 2);
    }

    @Test
    public void astraHourglassHasItsOwnSlot() {
        Assert.assertEquals(List.of(62), positions(HOURGLASS));
        Assert.assertEquals(List.of(62), positions(HOURGLASS + 2));
        Assert.assertSame(BodyPart.ZeroSecondary, BodyPart.getByVal(62));
    }

    @Test
    public void otherSecondariesStayInTheShieldSlot() {
        Assert.assertEquals(List.of(10, 110), positions(OTHER_ASTRA_SECONDARY));
    }

    @Test
    public void androidSlotsCoverTheWholeRange() {
        Assert.assertEquals(1200, BodyPart.APBase.getVal());
        Assert.assertEquals(1207, BodyPart.APWeapon.getVal());
        Assert.assertEquals(1208, BodyPart.APEyeAccessory.getVal());
        Assert.assertEquals(1209, BodyPart.APEarrings.getVal());
        Assert.assertEquals(1210, BodyPart.APRing1.getVal());
        Assert.assertEquals(1213, BodyPart.APRing4.getVal());
        Assert.assertEquals(1214, BodyPart.APEnd.getVal());
        Assert.assertTrue(positions(SWORD).contains(1207));
        Assert.assertTrue(positions(CASH_EYE).contains(1208));
        Assert.assertTrue(positions(CASH_EARRING).contains(1209));
        Assert.assertTrue(positions(CASH_RING).containsAll(List.of(1210, 1211, 1212, 1213)));
    }

    @Test
    public void betaSlotsMatchTheClientTable() {
        Assert.assertEquals(List.of(1500, 1501, 1502, 1503, 1504, 1505, 1506, 1507, 1508, 1509, 1510, 1511, 1512, 1513),
                List.of(BodyPart.ZeroEyeAccessory, BodyPart.ZeroHat, BodyPart.ZeroFaceAccessory, BodyPart.ZeroEarrings,
                        BodyPart.ZeroCape, BodyPart.ZeroTop, BodyPart.ZeroGloves, BodyPart.ZeroWeapon,
                        BodyPart.ZeroBottom, BodyPart.ZeroShoes, BodyPart.ZeroRing1, BodyPart.ZeroRing2,
                        BodyPart.ZeroPendant, BodyPart.ZeroExtendedPendant).stream().map(BodyPart::getVal).toList());
        Assert.assertEquals(1514, BodyPart.ZeroEnd.getVal());
    }

    @Test
    public void decorationSlotsKeepTheirNumbers() {
        Assert.assertTrue(positions(CASH_EYE).contains(BodyPart.DUEyeAccessory.getVal()));
        Assert.assertEquals(1305, BodyPart.DUEyeAccessory.getVal());
        Assert.assertEquals(1306, BodyPart.DUEarrings.getVal());
        Assert.assertEquals(1308, BodyPart.DUBottom.getVal());
        Assert.assertEquals(1309, BodyPart.DUShoes.getVal());
    }
}
