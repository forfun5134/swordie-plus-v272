# Magic Fireplace Coupon: the furniture item named by the coupon's info/furnitureID.
from net.swordie.ms.client.character.items import GiftBoxes

FURNITURE = 2677081

if not GiftBoxes.open(chr, parentID, [FURNITURE], [0], None, 0):
    sm.sendSayOkay("Please make room in your Setup inventory first.")
