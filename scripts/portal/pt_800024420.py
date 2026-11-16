# Old Memories : Second Memory -> Old Memories : Lost Memory
GENKOU = 9111023
BOX = 37
SECOND_MEMORY = 58776
LOST_MEMORY = 800024004

if sm.hasQuestCompleted(SECOND_MEMORY):
    sm.dispose()
sm.completeQuestNoCheck(SECOND_MEMORY)
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GENKOU)
sm.sendNext("#face0#You're MINE!")
sm.sendDelay(1500)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(LOST_MEMORY)
sm.dispose()
