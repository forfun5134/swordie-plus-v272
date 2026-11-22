# Unique Emblem/Secondary Weapon Box: the class's level-100 emblem, or the class's level-100 secondary
# for Angelic Buster, Xenon and Kaiser.
from net.swordie.ms.client.character.items import EquipDropFilter, GiftBoxes, SetBoxes

SECONDARIES = (1352503, 1352604, 1353004)  # Nova Truth Essence, Green Soul Ring, Octa Core Controller

item = 0
for secondary in SECONDARIES:
    if EquipDropFilter.isUsableBy(secondary, chr):
        item = secondary
        break
if item == 0:
    item = SetBoxes.classEmblem(chr)

if item == 0:
    sm.sendSayOkay("Your class has no emblem or secondary weapon for this box.")
elif not GiftBoxes.openRolled(chr, parentID, item, 0, "Unique", 0):
    sm.sendSayOkay("Please make room in your Equip inventory first.")
