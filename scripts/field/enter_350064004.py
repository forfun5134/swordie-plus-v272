# Hidden Street : Somewhere in Edelstein (350064004)
SECOND_SQUARE = 350064005

if not sm.hasQuest(33120):
    sm.dispose()
sm.hideUser(True)
sm.changeBGM("Bgm22/UndergroundPlace", 0, 0)
sm.sendDelay(1500)
sm.changeBGM("Bgm22/GelimerLab", 0, 0)
sm.sendDelay(5000)
sm.hideUser(False)
sm.warp(SECOND_SQUARE)
sm.dispose()
