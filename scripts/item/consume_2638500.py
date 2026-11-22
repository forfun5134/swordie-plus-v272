# Advanced EXP Voucher: EXP scaled to the character's level.
# GMS requires Lv. 260+; the client data has no amount, so this server uses the v272 table's
# 260-264 rate of one voucher per 0.0224% of a level, about 1.036B EXP at Lv. 260.
from net.swordie.ms.constants import GameConstants

MIN_LEVEL = 260
EXP_PER_VOUCHER = 1036000000

if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("#t%d:# can only be used by characters #b#eLv. 260#n#k or above." % parentID)
elif chr.getLevel() >= GameConstants.MAX_CHAR_LEVEL:
    sm.sendSayOkay("Maximum-level characters cannot benefit from this item.")
else:
    sm.consumeItem()
    chr.addExp(EXP_PER_VOUCHER)
    sm.sendSayOkay("You gained #b#e" + "{:,}".format(EXP_PER_VOUCHER) + "#k#n EXP.")
