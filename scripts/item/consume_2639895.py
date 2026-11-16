# Burning Flame Wings Coupon
from net.swordie.ms.client.character.items import GiftBoxes

WINGS = 1103893

sm.setSpeakerID(9010000)
if not GiftBoxes.open(chr, parentID, [WINGS], [0], None, 0):
    sm.sendSayOkay("You don't have enough space in your Equip inventory to receive the reward.")
