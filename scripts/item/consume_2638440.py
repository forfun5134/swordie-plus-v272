# Character Slot Expansion Coupon Voucher (2638440)
CHARACTER_SLOT_EXPANSION_COUPON = 2350001

if sm.canHold(CHARACTER_SLOT_EXPANSION_COUPON):
    sm.consumeItem()
    sm.giveItem(CHARACTER_SLOT_EXPANSION_COUPON)
sm.dispose()
