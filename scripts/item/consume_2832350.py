# Blueberry Farm Entry Pass: opens the farm for 24 hours, then enters it.
from java.lang import System

BLUEBERRY_FARM = 993300000
ACCESS_QUEST = 102990
MIN_LEVEL = 260
DAY_MS = 24 * 60 * 60 * 1000

if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. 260#n#k or above." % parentID)
elif sm.getFieldID() == BLUEBERRY_FARM:
    sm.sendSayOkay("You are already in the Blueberry Farm.")
else:
    now = System.currentTimeMillis()
    sm.setQRValue(ACCESS_QUEST, "access", "1")
    sm.setQRValue(ACCESS_QUEST, "expire", str(now + DAY_MS))
    sm.consumeItem()
    sm.warp(BLUEBERRY_FARM, 0)
