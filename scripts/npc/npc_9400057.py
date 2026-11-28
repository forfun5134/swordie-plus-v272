# Hyperspace Cube Control System (9400057), Hyperspace Cube Entrance (867110000). Hands in Investigate the Hyperspace
# Cube! (59788), with the same lines as q59788e. The Hyperspace Cube runs themselves are not built yet; the way out is
# the pt_3minBack portal.
INVESTIGATE_CUBE = 59788

if sm.hasQuest(INVESTIGATE_CUBE):
    sm.sendNext("Many of the clones aboard the ISS Pillager were abandoned by PULSAR during their escape.")
    sm.sendSayOkay("You have secured ISS Pillager, a research vessel commandeered, and later abandoned by PULSAR. The ship's Hyperspace Cube System is making your investigation difficult. However, the ship may contain other mystical creatures in need of rescue, or clues to the location of PULSAR's remnants.")
    sm.completeQuest(INVESTIGATE_CUBE)
sm.dispose()
