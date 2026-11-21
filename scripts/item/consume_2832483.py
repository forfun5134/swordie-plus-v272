# Lethe Label/Chat Ring Coupon
from net.swordie.ms.client.character.items import GiftBoxes

LABEL_RING = 1115915
CHAT_RING = 1115809

if not GiftBoxes.open(chr, parentID, [LABEL_RING, CHAT_RING], [0, 0], None, 0):
    sm.sendSayOkay("Please make room in your Equip inventory first.")
