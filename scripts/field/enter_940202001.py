# Sanctuary : Prologue (940202001)
ILLIUM_BEGINNER = 15000
HENESYS = 100000000
HUNTING_GROUND = 940202013

if chr.getJob() == ILLIUM_BEGINNER:
    sm.changeBGM("Bgm47/AsylumPiano", 0, 0)
    sm.lockInGameUI(True, False)
    sm.hideUser(True)
    sm.blind(True, 255, 0, 0, 0, 0)
    skip = sm.askTutorialSkip(HENESYS)
    sm.lockInGameUI(False, True)
    sm.warp(HENESYS if skip else HUNTING_GROUND)
sm.dispose()
