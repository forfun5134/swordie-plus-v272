execfile("scripts/quest/_boogies_lost_stuff.py")
execfile("scripts/npc/_edelstein_recycling.py")

if not resume_boogies_errand(36482) and not offer_battery_trade(sm, 4000597, "Cork Stopper"):
    FATTIE = 2159014

    sm.setSpeakerID(FATTIE)
    sm.sendSayOkay("I'm so hot, I'm probably blinding you. I also like balloons. And now, I won't share my balloons with you, so don't even ask.")
