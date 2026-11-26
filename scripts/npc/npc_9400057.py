# Hyperspace Cube Control System (9400057), Hyperspace Cube Entrance (867110000). Hands in Investigate the Hyperspace
# Cube! (59788); otherwise it only offers the way back, since the Hyperspace Cube runs themselves are not built yet and
# the map has no other way out than the pt_3minBack portal.
execfile("scripts/quest/_stellar.py")

INVESTIGATE_CUBE = 59788

if sm.hasQuest(INVESTIGATE_CUBE):
    sm.sendNext("Many of the clones aboard the ISS Pillager were abandoned by PULSAR during their escape.")
    sm.sendSayOkay("The ship's Hyperspace Cube System is making any investigation difficult. Further access is not available yet.")
    sm.completeQuest(INVESTIGATE_CUBE)
elif sm.sendAskYesNo("The Hyperspace Cube is not available yet. Leave the ISS Pillager?"):
    sm.warp(returnMapOf(LEAFRE_FOREST_MAP))
sm.dispose()
