# Operation Ultima (window 1795 button:getExpCoupon, and the NPC click): the stored 3x EXP Coupons.
# The three dialog lines are GMS's own from the 2026-11-22 capture (npc 9063969); the trade question is not in that
# dump, so it is a plain sentence here.
from net.swordie.ms.client.character.ultima import UltimaReport

stored = UltimaReport.coupons(chr)
if stored < 1:
    sm.sendSayOkay("You have no 3x EXP Coupons stored.")
    sm.dispose()
else:
    count = sm.sendAskNumber("\r\nCurrent 3x EXP Coupon(s): #e" + str(stored) + "#n\r\n\r\n"
                             "How many of the following would you like to claim? #b#i2450163:# #t2450163:##k\r\n"
                             "\r\n\r\n#r* Every time you claim supplies, you'll get\r\n"
                             "    #e#t2450163:##n#r #ex3#n.",
                             1, 0, stored)
    if count > 0:
        if sm.sendAskYesNo("Would you like to claim the supplies now?\r\n\r\n"
                           "#b#e#i2450163:# #t2450163:# #rx" + str(count) + "#n#k"):
            sm.sendSayOkay(UltimaReport.claimCoupons(chr, count))
    left = UltimaReport.coupons(chr)
    if left >= UltimaReport.TRADE_COUPONS:
        if sm.sendAskYesNo("Would you like to trade " + str(UltimaReport.TRADE_COUPONS) + " of the stored "
                           "3x EXP Coupons for #b#i2450198:# #t2450198:##k?"):
            sm.sendSayOkay(UltimaReport.tradeCoupons(chr))
    sm.dispose()
