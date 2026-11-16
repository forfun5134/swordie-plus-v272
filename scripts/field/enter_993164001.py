# Toolen City : Somewhere in Toolen City (993164001)
KAIN_BEGINNER = 6003
EAST_SIDE_4 = 410000419
OPENING = 993164003

if chr.getJob() == KAIN_BEGINNER:
    sm.lockInGameUI(True, False)
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.changeBGM("Bgm00/Silence", 0, 0)
    skip = sm.askTutorialSkip(EAST_SIDE_4)
    sm.lockInGameUI(False, True)
    sm.warp(EAST_SIDE_4 if skip else OPENING)
sm.dispose()
