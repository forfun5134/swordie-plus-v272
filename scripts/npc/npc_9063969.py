# Operation Ultima (window 1795 button:getExpCoupon, window 1794's attendPass/skillPass buttons, and the NPC click):
# the stored 3x EXP Coupons and the two "Use" passes of the Supply Report and Training Report.
# The coupon dialog lines are GMS's own from the 2026-11-22 capture (npc 9063969), and the pass line is the
# 2026-11-23 capture's; the coupon trade question is in neither dump, so it is a plain sentence here.
from net.swordie.ms.client.character.ultima import UltimaReport

# only UltimaReport starts this script with an action; started bare (the NPC click) it is the coupon dialog
try:
    pending = action
except NameError:
    pending = None
# the bindings are shared between runs of this script type: clear it so a later coupon dialog is not a pass dialog
action = None

if pending == "supplyPass":
    if sm.sendAskYesNo("Each use of a Supply Pass costs #b3,000 Maple Points#k.\r\n\r\n"
                       "Use one for #ceach missed completion# in the #clast week#?"):
        refusal = UltimaReport.useSupplyPass(chr)
        if refusal is None:
            sm.sendSayOkay("The Supply Pass counted one missed check-in.")
        else:
            sm.sendSayOkay(refusal.message())
    sm.dispose()
elif pending == "defencePass":
    if sm.sendAskYesNo("Each use of a Defence Pass costs #b3,000 Maple Points#k.\r\n\r\n"
                       "Use one for #ceach missed completion# in the #clast week#?"):
        refusal = UltimaReport.useDefencePass(chr)
        if refusal is None:
            sm.sendSayOkay("The Defence Pass counted one missed completion: #b2,000#k Defence Mission kills.")
        else:
            sm.sendSayOkay(refusal.message())
    sm.dispose()
else:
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
