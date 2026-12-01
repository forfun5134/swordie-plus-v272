execfile("scripts/npc/_edelstein_recycling.py")

if not offer_battery_trade(sm, 4000596, "Morning Glory"):
    sm.sendSayOkay("Just looking at a balloon makes me happy. I feel like I could float into the air, too! Hehe.")
