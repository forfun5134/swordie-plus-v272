# Hidden Street : Culvert Entrance (993217315)
STRANGER_AT_THE_GATE = 36652
STRANGE_PATH_2 = 993217316

if sm.hasQuestCompleted(STRANGER_AT_THE_GATE):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.changeBGM("Bgm12/AcientRemain", 0, 0)
sm.zoomCamera(0, 900, 0, -89, -155)
sm.sendDelay(2000)
sm.zoomCamera(2000, 900, 2000, -276, -155)
sm.sendDelay(2000)
sm.warp(STRANGE_PATH_2)
sm.dispose()
