# Vestige of Erion Coupon (2831435, 2831464): one Vestige of Erion per coupon, for the Astra Secondary Weapon quests
VESTIGE_OF_ERION = 4009615

count = sm.getQuantityOfItem(parentID)
if count > 0 and sm.canHold(VESTIGE_OF_ERION, count):
    sm.consumeItem(parentID, count)
    sm.giveItem(VESTIGE_OF_ERION, count)
else:
    sm.chat("You need a free slot in your ETC inventory.")
