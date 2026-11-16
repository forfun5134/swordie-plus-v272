# Beyond Burning Title Coupon
from net.swordie.ms.client.character.items import GiftBoxes

TITLE = 3700877

sm.setSpeakerID(9010000)
if not GiftBoxes.open(chr, parentID, [TITLE], [0], None, 0):
    sm.sendSayOkay("You don't have enough space in your Setup inventory to receive the reward.")
