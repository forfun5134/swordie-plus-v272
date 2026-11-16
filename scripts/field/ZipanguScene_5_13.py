# Zipangu : Mushroom Shrine (800024011)
BOX_FLIP = 57
BOX = 37
KINO_KONOKO = 9110002
MUSHROOM_SHRINE = 800000000
DUMMY_DUMMY = 58755
CLEAR_EXP = 53777000

if sm.hasQuestCompleted(DUMMY_DUMMY):
    sm.dispose()
sm.completeQuestNoCheck(DUMMY_DUMMY)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.lockInGameUI(True, False)
kino_konoko = sm.sendNpcController(KINO_KONOKO, 2395, -290)
sm.showNpcSpecialActionByObjectId(kino_konoko, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.forcedMove(False, 300)
sm.sendDelay(1)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Kino! I brought the Wood Element.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#Then we finally have all of them!")
sm.setParam(BOX_FLIP)
sm.sendSay("Let's hurry to Takeno!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KINO_KONOKO)
sm.sendSay("#face0#...Yeah!")
sm.sendDelay(500)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sayMonologue("#fs22#Tales from the Mushroom Shrine", 1)
sm.sendDelay(1200)
sm.lockInGameUI(False, True)
sm.warp(MUSHROOM_SHRINE)
sm.dispose()
