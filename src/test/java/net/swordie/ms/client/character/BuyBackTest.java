package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

/**
 * Buying back what was just sold to a shop (audit F-49). The guild's Merchandising raised the sale, but the buy-back
 * was priced at the item's own price, so sell and buy back again paid out the bonus every time.
 */
public class BuyBackTest {

    @Test
    public void aBuyBackCostsWhatTheSalePaid() {
        Char chr = new Char();
        Item sold = new Item(4000000, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                Item.Type.ITEM);
        sold.setQuantity(100);

        chr.addItemToBuyBack(sold, 1150);

        Assert.assertEquals(1150, chr.getBuyBack().get(0).getPrice());
    }
}
