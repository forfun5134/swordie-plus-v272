# Sovereign Summoner Title Coupon
from net.swordie.ms.client.character.items import GiftBoxes

TITLE = 3700879

if not GiftBoxes.open(chr, parentID, [TITLE], [0], None, 0):
    sm.sendSayOkay("Please make room in your Setup inventory first.")
