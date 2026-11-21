# Symbol Selector Coupon: five Arcane Symbol Selector Coupons or two Sacred Symbol Selector Coupons.
ARCANE_SELECTOR = 2630437
SACRED_SELECTOR = 2633336
CHOICES = {0: (ARCANE_SELECTOR, 5), 1: (SACRED_SELECTOR, 2)}
ADMINISTRATOR = 9010000

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(ADMINISTRATOR)
choice = sm.sendNext("Please select the symbol coupon you'd like.\r\n\r\n"
                     "#L0# #b#i%d:# #t%d:# x5#k#l\r\n"
                     "#L1# #b#i%d:# #t%d:# x2#k#l"
                     % (ARCANE_SELECTOR, ARCANE_SELECTOR, SACRED_SELECTOR, SACRED_SELECTOR))
if choice not in CHOICES:
    sm.dispose()
item, count = CHOICES[choice]
if not sm.canHold(item, count):
    sm.sendSayOkay("Please make room in your Use inventory first.")
    sm.dispose()
sm.consumeItem()
sm.giveItem(item, count)
sm.sendSayOkay("You received #i%d:# #t%d:# x%d." % (item, item, count))
sm.dispose()
