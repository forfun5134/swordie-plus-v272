# Max Slot Selector Coupon x4 Voucher
MAX_SLOT_SELECTOR = 2639827
COUNT = 4

sm.setSpeakerID(9010000)
if sm.canHold(MAX_SLOT_SELECTOR, COUNT):
    sm.consumeItem()
    sm.giveItem(MAX_SLOT_SELECTOR, COUNT)
    sm.sendSayOkay("You received #i%d:# #t%d:# x%d." % (MAX_SLOT_SELECTOR, MAX_SLOT_SELECTOR, COUNT))
else:
    sm.sendSayOkay("Please make room in your Use inventory first.")
