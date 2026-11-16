# Burning Flame Sunglasses Coupon
from net.swordie.ms.client.character.items import GiftBoxes

SUNGLASSES = 1022394

sm.setSpeakerID(9010000)
if not GiftBoxes.open(chr, parentID, [SUNGLASSES], [0], None, 0):
    sm.sendSayOkay("You don't have enough space in your Equip inventory to receive the reward.")
