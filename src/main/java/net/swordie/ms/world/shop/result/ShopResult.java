package net.swordie.ms.world.shop.result;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import net.swordie.ms.world.shop.ShopPurchases;

import java.util.List;
import java.util.Map;

/**
 * Created on 3/29/2018.
 */
public class ShopResult implements Encodable {

    private ShopResultType type;
    private NpcShopDlg shop;
    private int arg1;
    private int arg2;
    private int arg3;
    private boolean buyBack;
    private List<NpcShopItem> buyBackItems;
    private Map<Integer, Long> bought = Map.of();

    public ShopResult(ShopResultType type) {
        this.type = type;
    }

    /** v271 SHOP_RESULT switch (0x143fbdb30): a new type 4 (string only), so v265 types 4..37 are one higher. */
    public static int v271Type(int v265Type) {
        return v265Type >= 4 ? v265Type + 1 : v265Type;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(v271Type(type.getVal()));
        switch (type) {
            case Buy:
                outPacket.encodeByte(buyBack);
                if (buyBack) {
                    outPacket.encodeInt(arg1); // the client drops this buy-back row (0x143fcbae0)
                } else {
                    outPacket.encodeInt(arg2); // item id
                    outPacket.encodeInt(arg3); // remaining stock, -1 = no limit (GMS: 10 bytes in all)
                }
                break;
            case Update:
                shop.encode(outPacket, buyBackItems, bought);
                break;
            case Success:
                outPacket.encodeInt(arg1); // nItemID
                break;
            default:
                outPacket.encodeInt(arg1);
                break;
        }
    }

    public static ShopResult buy(int itemId, int remainingStock) {
        ShopResult sr = new ShopResult(ShopResultType.Buy);

        sr.arg2 = itemId;
        sr.arg3 = remainingStock;

        return sr;
    }

    public static ShopResult buyBack(int buyBackIndex) {
        ShopResult sr = new ShopResult(ShopResultType.Buy);

        sr.buyBack = true;
        sr.arg1 = buyBackIndex;

        return sr;
    }

    public static ShopResult msg(ShopResultType srt) {
        return new ShopResult(srt);
    }

    public static ShopResult intMsg(ShopResultType srt, int val) {
        ShopResult sr = new ShopResult(srt);

        sr.arg1 = val;

        return sr;
    }

    public static ShopResult sellSuccess(int soldItemId) {
        ShopResult sr = new ShopResult(ShopResultType.Success);

        sr.arg1 = soldItemId;

        return sr;
    }

    public static ShopResult update(Char chr, NpcShopDlg nsd) {
        ShopResult sr = new ShopResult(ShopResultType.Update);

        sr.shop = nsd;
        sr.buyBackItems = chr.getBuyBack();
        sr.bought = ShopPurchases.bought(chr.getId(), nsd);

        return sr;
    }
}
