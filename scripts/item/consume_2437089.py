# Pendant of the Spirit Coupon (7 Days) (2437089)
PENDANT_OF_THE_SPIRIT = 1122215
SEVEN_DAYS = 168

if sm.canHold(PENDANT_OF_THE_SPIRIT):
    sm.consumeItem()
    sm.giveItemWithExpiry(PENDANT_OF_THE_SPIRIT, SEVEN_DAYS)
sm.dispose()
