# Eternal Forest : Hut by the Forest (875011000)
LYNN_BEGINNER = 17001
FOREST_DEPTHS_4 = 875010231
FIRST_JOB_LEVEL = 10

if chr.getJob() == LYNN_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    if not sm.askTutorialSkip(FOREST_DEPTHS_4) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(FOREST_DEPTHS_4)
sm.dispose()
