# Narin : On Piney Breezebreak Road (993165501)
LARA_BEGINNER = 16001
SUN_MOTTLED_PLATEAU = 410004000
FIRST_JOB_LEVEL = 10

if chr.getJob() == LARA_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0, 2)
    if not sm.askTutorialSkip(SUN_MOTTLED_PLATEAU) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(SUN_MOTTLED_PLATEAU)
sm.dispose()
