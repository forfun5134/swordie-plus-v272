# Hejin (875003010): Xiao Xiao and Mo Xuan arrive in Hejin (65927 Onwards, to Hejin!)
execfile("scripts/quest/_moxuan_story.py")
HEJIN_TOWN = 875001000
ONWARDS_TO_HEJIN = 65927
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.createFieldTextEffect("#fs18##eHejin", 100, 1000, 6, -50, -50, 1, 4, 0, 0, 0)
sm.sendDelay(10000)
sm.startQuest(ONWARDS_TO_HEJIN)
sm.setQuestEx(ONWARDS_TO_HEJIN, "chk", "1")
sm.blind(True, 255, 0, 0, 0, 600)
sm.sendDelay(900)
sm.lockInGameUI(False, True)
sm.warp(HEJIN_TOWN)
sm.dispose()

