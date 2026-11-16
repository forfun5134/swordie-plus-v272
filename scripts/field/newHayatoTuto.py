# Hayato's first map (807100010)
HAYATO_BEGINNER = 4001
MOMIJIGAOKA = 807000000
FIRST_JOB_LEVEL = 10

if chr.getJob() == HAYATO_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    if not sm.askTutorialSkip(MOMIJIGAOKA) and chr.getLevel() < FIRST_JOB_LEVEL:
        sm.addLevel(FIRST_JOB_LEVEL - chr.getLevel())
    sm.lockInGameUI(False, True)
    sm.warp(MOMIJIGAOKA)
sm.dispose()
