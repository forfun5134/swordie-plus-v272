# Miracle Circulator x10 Coupon
MIRACLE_CIRCULATOR = 5062800
COUNT = 10

if sm.canHold(MIRACLE_CIRCULATOR, COUNT):
    sm.consumeItem()
    sm.giveItem(MIRACLE_CIRCULATOR, COUNT)
    sm.sendSayOkay("You received #i%d:# #t%d:# x%d." % (MIRACLE_CIRCULATOR, MIRACLE_CIRCULATOR, COUNT))
else:
    sm.sendSayOkay("Please make room in your Cash inventory first.")
