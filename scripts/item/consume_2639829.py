# Sweet Spirit (30 Days) Box. givePet sets the pet's dateDead from its WZ life (30 days).
PET = 5002796

if sm.canHold(PET):
    sm.consumeItem()
    sm.givePet(PET)
    sm.sendSayOkay("You received the #bSweet Spirit#k pet for #b30 days#k.")
else:
    sm.sendSayOkay("Please make room in your Cash inventory first.")
