# Erimos : Somewhere Near the Desert (993166800)
KHALI_BEGINNER = 15003
ERIMOS_RESIDENTIAL_AREA = 410007500
FIRST_JOB_LEVEL = 10

if chr.getJob() == KHALI_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.hideUser(True)
    sm.blind(True, 255, 0, 0, 0, 0)
    if not sm.askTutorialSkip(ERIMOS_RESIDENTIAL_AREA) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(ERIMOS_RESIDENTIAL_AREA)
sm.dispose()
