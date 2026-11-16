# Glowing Cube x200 Coupon (2636461)
GLOWING_CUBE = 5062028

if sm.canHold(GLOWING_CUBE):
    sm.consumeItem()
    sm.giveItem(GLOWING_CUBE, 200)
sm.dispose()
