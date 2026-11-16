# 23012 Path of the Wild Hunter - end: the jaguar habitat (931000331) finishes the quest
execfile("scripts/quest/_edelstein_resistance.py")

JAGUAR_HABITAT = 931000331

if chr.getJob() == 3000 and chr.getLevel() >= 10:
    if confirm(BELLE, BELLE_RESISTANCE, "#face0#You ARE ready, right? 'Cause we're about meet some Jaguars."):
        sm.warp(JAGUAR_HABITAT)
else:
    sm.setSpeakerID(BELLE_RESISTANCE)
    sm.sendSayOkay("I don't think you are quite ready to become a Wild Hunter.")
sm.dispose()
