# Dominator Pendant Box: a 15-Star Unique Dominator Pendant, granted immediately.
from net.swordie.ms.client.character.items import GiftBoxes

PENDANT = 1122428

if not GiftBoxes.openRolled(chr, parentID, PENDANT, 15, "Unique", 0):
    sm.sendSayOkay("Please make room in your Equip inventory first.")
