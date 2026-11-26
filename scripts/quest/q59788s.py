# 59788 [Stellar Detectives] Investigate the Hyperspace Cube! - start. Unlocks after A Conspiracy, Continued (59741) and is
# handed in to the Hyperspace Cube Control System (9400057), who stands only in Hyperspace Cube Entrance (867110000).
# Nothing else leads there, so accepting the quest takes the player in. The way back (the Control System, or the
# pt_3minBack portal) returns them to the map they accepted it from.
execfile("scripts/quest/_stellar.py")

HYPERSPACE_CUBE_ENTRANCE = 867110000

rememberReturnMap()
sm.startQuest(parentID)
sm.systemMessage("You board the ISS Pillager. Speak to the Hyperspace Cube Control System.")
sm.warp(HYPERSPACE_CUBE_ENTRANCE, 0)
sm.dispose()
