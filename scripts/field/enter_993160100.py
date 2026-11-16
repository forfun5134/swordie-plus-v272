# Hidden Street : Hermitage (993160100)
HOYOUNG_BEGINNER = 16000
CHEONG_WOON_MARKETPLACE = 410000200
FIRST_JOB_LEVEL = 10

if chr.getJob() == HOYOUNG_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    sm.blind(True, 255, 0, 0, 0, 0, 2)
    if not sm.askTutorialSkip(CHEONG_WOON_MARKETPLACE) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(CHEONG_WOON_MARKETPLACE)
sm.dispose()
