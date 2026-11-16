package net.swordie.ms.connection.packet;

import net.swordie.ms.world.shop.NpcShopItem;
import net.swordie.ms.world.shop.result.ShopResult;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** SHOP_RESULT purchase answers and the Crystal Collector's period check answer. */
public class ShopDlgGoldenTest {

    @Test
    public void purchaseAnswersWithTheItemAndStockLeft() {
        assertBytes("AF09 00 00 F8A41400 9F860100", ShopDlg.shopResult(ShopResult.buy(1352952, 99999)));
    }

    @Test
    public void purchaseStockIsTheListedStockLessTheQuantityBought() {
        assertBytes("AF09 00 00 ADD21E00 8B949800", ShopDlg.shopResult(ShopResult.buy(2020013, listed(9999999).stockAfterBuy(500))));
        assertBytes("AF09 00 00 F4172500 97860100", ShopDlg.shopResult(ShopResult.buy(2430964, listed(100000).stockAfterBuy(9))));
        assertBytes("AF09 00 00 83921E00 00000000", ShopDlg.shopResult(ShopResult.buy(2003587, listed(1).stockAfterBuy(1))));
    }

    @Test
    public void buyBackAnswersWithTheBuyBackRowOnly() {
        assertBytes("AF09 00 01 00000000", ShopDlg.shopResult(ShopResult.buyBack(0)));
    }

    @Test
    public void collectorPeriodCheckAnswersUnchanged() {
        assertBytes("B009 00", ShopDlg.shopCollectorInit(null, false));
    }

    private static NpcShopItem listed(int stock) {
        NpcShopItem nsi = new NpcShopItem();
        nsi.setBuyLimit(stock);
        return nsi;
    }
}
