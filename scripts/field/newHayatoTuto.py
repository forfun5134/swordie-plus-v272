# Hayato's first map (807100010): the story's SKIP / PLAY screen, then Momijigaoka
HAYATO_BEGINNER = 4001
MOMIJIGAOKA = 807000000

if chr.getJob() == HAYATO_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.askTutorialSkip(MOMIJIGAOKA)
    sm.lockInGameUI(False, True)
    sm.warp(MOMIJIGAOKA)
sm.dispose()
