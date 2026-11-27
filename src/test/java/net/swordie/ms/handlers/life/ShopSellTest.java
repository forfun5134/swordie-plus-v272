package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

/**
 * How handleShopSell lists a sale for buy-back (audit F-49). Char.addItemToBuyBack takes the price, but the sell
 * handler has to pass it: priced at the item's own price, the guild's Merchandising paid out on every sell and buy back.
 */
public class ShopSellTest {

    @Test
    public void aSaleIsListedForBuyBackAtWhatItPaid() {
        Char chr = new Char();
        Item sold = new Item(4000000, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                Item.Type.ITEM);
        sold.setQuantity(200);

        ShopModule.listForBuyBack(chr, sold, (short) 100, 1150);

        Assert.assertEquals(1150, chr.getBuyBack().get(0).getPrice());
        Assert.assertEquals(100, chr.getBuyBack().get(0).getItem().getQuantity());
        Assert.assertEquals(200, sold.getQuantity()); // the entry is a copy
    }

    @Test
    public void aSaleOverTwoBillionIsBoughtBackAtWhatItPaid() {
        Char chr = new Char();
        Item sold = new Item(4000000, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                Item.Type.ITEM);

        ShopModule.listForBuyBack(chr, sold, (short) 1, 4_000_000_000L);

        Assert.assertEquals(4_000_000_000L, chr.getBuyBack().get(0).getPrice());
    }

    @Test
    public void theBuyBackTabKeepsTheLastTenSales() {
        Char chr = new Char();
        for (int i = 0; i < Char.BUY_BACK_MAX + 2; i++) {
            Item sold = new Item(4000000 + i, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.ETC, false,
                    Item.Type.ITEM);
            ShopModule.listForBuyBack(chr, sold, (short) 1, 1);
        }

        Assert.assertEquals(Char.BUY_BACK_MAX, chr.getBuyBack().size());
        Assert.assertEquals(4000002, chr.getBuyBack().get(0).getItemID());
        Assert.assertEquals(4000011, chr.getBuyBack().get(Char.BUY_BACK_MAX - 1).getItemID());
    }
}
