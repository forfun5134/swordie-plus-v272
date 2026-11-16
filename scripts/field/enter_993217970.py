# Hidden Street : Somewhere in the Temple of Time (993217970)
SHADE_BEGINNER = 2005
PANTHEON = 400000000
FIRST_JOB_LEVEL = 10

if chr.getJob() == SHADE_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    if not sm.askTutorialSkip(PANTHEON) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(PANTHEON)
sm.dispose()
