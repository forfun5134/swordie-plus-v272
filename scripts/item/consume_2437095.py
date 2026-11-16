# Pendant of the Spirit Coupon (30 Days) (2437095)
PENDANT_OF_THE_SPIRIT = 1122215
THIRTY_DAYS = 720

if sm.canHold(PENDANT_OF_THE_SPIRIT):
    sm.consumeItem()
    sm.giveItemWithExpiry(PENDANT_OF_THE_SPIRIT, THIRTY_DAYS)
sm.dispose()
