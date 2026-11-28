package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.CustomConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.ShopPurchases;
import net.swordie.ms.world.shop.result.ShopResult;

import java.util.List;

/**
 * Created on 3/28/2018.
 */
public class ShopDlg {

    /**
     * Soul Crystal window settings GMS v272 sends in every window, stored by the 272 handler 0x140cea520 at these client
     * addresses (no exported reader says what they mean).
     */
    private static final int GMS_SETTING_1494B3B74 = 14;
    private static final boolean GMS_FLAG_1490D43BC = true;

    public static OutPacket openShop(Char chr, int petTemplateID, NpcShopDlg nsd) {
        OutPacket outPacket = new OutPacket(OutHeader.SHOP_OPEN);

        outPacket.encodeInt(nsd.getNpcTemplateID());
        outPacket.encodeByte(petTemplateID != 0);
        if (petTemplateID != 0) {
            outPacket.encodeInt(petTemplateID);
        }
        nsd.visibleTo(chr).encode(outPacket, chr.getBuyBack(), ShopPurchases.bought(chr.getId(), nsd));

        return outPacket;
    }

    public static OutPacket shopResult(ShopResult shopResult) {
        OutPacket outPacket = new OutPacket(OutHeader.SHOP_RESULT);

        shopResult.encode(outPacket);

        return outPacket;
    }

    public static OutPacket shopCollectorInit(Char chr) {
        return shopCollectorInit(chr, true);
    }

    /** Without a refresh it is the answer to the client's period check: nothing changed, and it may check again. */
    public static OutPacket shopCollectorInit(Char chr, boolean doRefresh) {
        OutPacket outPacket = new OutPacket(OutHeader.SHOP_COLLECTOR_INIT);

        outPacket.encodeByte(doRefresh);
        if (doRefresh) {
            outPacket.encodeInt(1); // ??
            outPacket.encodeLong(0); // ??
            outPacket.encodeInt(2); // 0 = no show (buffer of 4)
            outPacket.encodeInt(0); // % increase price, 10 being 10% more $$$ (additionally increases meso price after the increase below)
            outPacket.encodeInt(GMS_SETTING_1494B3B74);
            outPacket.encodeByte(GMS_FLAG_1490D43BC);
            outPacket.encodeInt(BossLootConstants.getPowerCrystalPricePercent(worldType(chr),
                    ServerFeatures.forCharacter(chr)));

            // the client prices a crystal only from the listed periods, so the current one is listed and then sent
            // again on its own
            List<BossLootConstants.ShopPeriod> periods = BossLootConstants.getPowerCrystalShopPeriods();
            outPacket.encodeInt(periods.size());
            for (BossLootConstants.ShopPeriod period : periods) {
                encodePricePeriod(outPacket, chr, period);
            }
            encodePricePeriod(outPacket, chr, periods.getLast());
        }

        return outPacket;
    }

    private static void encodePricePeriod(OutPacket outPacket, Char chr, BossLootConstants.ShopPeriod period) {
        outPacket.encodeLong(period.start()); // start date to display
        outPacket.encodeLong(period.end()); // end date to display
        List<BossLootConstants.ShopCrystal> rows = period.rows();
        outPacket.encodeInt(rows.size());
        for (BossLootConstants.ShopCrystal row : rows) {
            outPacket.encodeInt(row.crystal()); // mobName
            outPacket.encodeLong(BossLootConstants.getPowerCrystalSellPrice(row.price(), ServerFeatures.forCharacter(chr)));
            outPacket.encodeInt(row.icon()); // mobIcon
        }
    }

    private static WorldType worldType(Char chr) {
        return chr.getWorld() == null ? WorldType.Normal : chr.getWorld().getWorldType();
    }

}
