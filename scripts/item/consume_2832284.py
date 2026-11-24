# Sacred Symbol: Shangri-La Lv. 5 Coupon
from net.swordie.ms.loaders import ItemData

MIN_LEVEL = 270
SYMBOL = 1713003

sm.setSpeakerID(9010000)
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. %d#n#k or above." % (parentID, MIN_LEVEL))
elif sm.canHold(SYMBOL):
    symbol = ItemData.getItemDeepCopy(SYMBOL)
    symbol.setSymbolLevel(5)
    symbol.initSymbolStats(5, 0, chr.getJob())
    sm.consumeItem(parentID)
    chr.addItemToInventory(symbol)
else:
    sm.sendNext("You don't have enough free slots in your EQUIP inventory to receive the reward.")
