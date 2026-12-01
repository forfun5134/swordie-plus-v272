# Radiant Niniel Pet Package. givePet sets each pet's dateDead from its WZ life.
from net.swordie.ms.enums import InvType

PETS = [5004018, 5004019, 5004020]

if sm.getEmptyInventorySlots(InvType.CASH) >= len(PETS):
    sm.consumeItem()
    for pet in PETS:
        sm.givePet(pet)
    sm.sendSayOkay("You received #bNiniel of Faith#k, #bNiniel of Wishes#k, and #bNiniel of Hope#k.")
else:
    sm.sendSayOkay("Please make room in your Cash inventory first.")
