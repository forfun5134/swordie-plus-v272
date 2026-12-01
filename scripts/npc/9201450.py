# Matilda (9201450), Purveyor of Useful Items.
# modernms: her shop came from v265 data (V180) priced in a point currency (quest record 59520) that v271 has no name
# for and nothing gives. Upstream's V288 deleted those rows; this builds the same shop here, priced in mesos.
from net.swordie.ms.world.shop import NpcShopDlg, NpcShopItem
from net.swordie.ms.connection.packet import ShopDlg

MATILDA = 9201450
MESO_PRICE = 500000
# V180_Town_Shops_v265.sql, in the same order
ITEMS = [3010043, 3010119, 3010431, 3015659, 3015606, 3015581, 2431965, 2432846, 2432640, 2432749, 2433715,
         2433775, 2433776, 2433830, 2433831, 2433913, 2433981, 2022730, 2022731, 2022729, 2022728, 2049152, 2049611]

chr = sm.getChr()
if chr.getShop() is None:
    shop = NpcShopDlg()
    shop.setShopID(MATILDA)
    shop.setNpcTemplateID(MATILDA)
    for itemID in ITEMS:
        nsi = NpcShopItem()
        nsi.setShopID(MATILDA)
        nsi.setItemID(itemID)
        nsi.setPrice(MESO_PRICE)
        nsi.setTabIndex(1)
        nsi.setQuantity(1)
        nsi.setMaxPerSlot(9999)
        shop.addItem(nsi)
    chr.setShop(shop)
    chr.write(ShopDlg.openShop(chr, 0, shop))
