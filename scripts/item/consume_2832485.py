# Lil Fel Pet Package. givePet sets the pet's dateDead from its WZ life (90 days).
PET = 5002902
STAR_TRAIL = 1803225

if sm.canHold(PET) and sm.canHold(STAR_TRAIL):
    sm.consumeItem()
    sm.givePet(PET)
    sm.giveItem(STAR_TRAIL)
    sm.sendSayOkay("You received #bLil Fel#k and #bLil Fel's Star Trail#k.")
else:
    sm.sendSayOkay("Please make room in your Cash and Equip inventories first.")
