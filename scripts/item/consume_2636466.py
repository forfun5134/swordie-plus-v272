# Bright Cube x200 Coupon (2636466)
BRIGHT_CUBE = 5062029

if sm.canHold(BRIGHT_CUBE):
    sm.consumeItem()
    sm.giveItem(BRIGHT_CUBE, 200)
sm.dispose()
