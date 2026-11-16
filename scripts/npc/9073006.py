# Wence, Silent Crusade Supply Merchant (Npc.wz info/shop): no shop list for him yet, so his String.wz line instead
SUPPLY_SHOP = 9073006

if sm.hasShop(SUPPLY_SHOP):
    sm.openShop(SUPPLY_SHOP)
else:
    sm.sendSayOkay("I take care of the supplies for the Silent Crusade.")
