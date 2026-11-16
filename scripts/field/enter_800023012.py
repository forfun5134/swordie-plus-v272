# Fox's Bluff : To the Legendary Cherry 2 (800023012)
LEGENDARY_CHERRY = 58762
BOX_FLIP = 57

if sm.hasQuestCompleted(LEGENDARY_CHERRY):
    sm.dispose()
sm.setQuestEx(LEGENDARY_CHERRY, "stage", "2")
sm.lockInGameUI(True, False)
sm.sendDelay(3000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Is that the Legendary Cherry tree?")
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.dispose()
