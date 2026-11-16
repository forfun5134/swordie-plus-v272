# Perion : Deserted Research Lab (910090300)
EXPLORER_BEGINNER = 0
PATHFINDER_1 = 301
KARUPPA_FOREST_ENTRANCE = 100051010
RUINS_INTERIOR_1 = 910090301

if chr.getJob() == EXPLORER_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.hideUser(True)
    sm.changeBGM("Bgm51/Pathfinder", 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0)
    skip = sm.askTutorialSkip(KARUPPA_FOREST_ENTRANCE)
    if skip:
        sm.jobAdvance(PATHFINDER_1)
    sm.lockInGameUI(False, True)
    sm.warp(KARUPPA_FOREST_ENTRANCE if skip else RUINS_INTERIOR_1)
sm.dispose()
