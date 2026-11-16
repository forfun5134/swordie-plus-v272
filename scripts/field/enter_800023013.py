# Fox's Bluff : The Legendary Cherry Tree (800023013)
BOX_FLIP = 57
FOX_S_BLUFF = 800023014
LEGENDARY_CHERRY = 58762
CLEAR_EXP = 5377700

if sm.hasQuestCompleted(LEGENDARY_CHERRY):
    sm.dispose()
sm.completeQuestNoCheck(LEGENDARY_CHERRY)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("I found the Legendary Cherry tree!")
sm.sendDelay(2000)
sm.sendNext("But nobody seems to have noticed...")
sm.sendDelay(1500)
sm.sendNext("Maybe I need to get their attention? Uh oh, I'm losing my balance!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(FOX_S_BLUFF)
sm.dispose()
