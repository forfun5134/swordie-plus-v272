execfile("scripts/quest/_boogies_lost_stuff.py")
execfile("scripts/npc/_edelstein_recycling.py")

if not resume_boogies_errand(36481) and not offer_battery_trade(sm, 2120000, "Pet Food"):
    sm.sendSayOkay("Please line up in the back if you want a balloon from Checky.")
