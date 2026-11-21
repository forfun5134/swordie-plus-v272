# Sovereign of Oaths Effect Coupon
from net.swordie.ms.client.character.items import GiftBoxes

EFFECT = 5010492

if not GiftBoxes.open(chr, parentID, [EFFECT], [0], None, 0):
    sm.sendSayOkay("Please make room in your Cash inventory first.")
