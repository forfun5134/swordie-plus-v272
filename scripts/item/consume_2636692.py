# Safety Charm x1 Coupon (2636692)
SAFETY_CHARM = 5130000

if sm.canHold(SAFETY_CHARM):
    sm.consumeItem()
    sm.giveItem(SAFETY_CHARM)
sm.dispose()
