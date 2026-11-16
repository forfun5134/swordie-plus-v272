# Old Memories : Fourth Memory (800024460)
THIRD_MEMORY = 58777
BOX = 37
ACOLYTE = 9111035

if sm.hasQuestCompleted(THIRD_MEMORY):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(1500)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ACOLYTE)
sm.sendNext("#face0#What should I do? The cucumbers grown by the village are not suitable for the rite...")
sm.sendSay("#face0#I know, I can use Wild Cucumbers! 5 should be enough.\r\n#r(Gather by pressing the Spacebar.)#k")
sm.sendDelay(1500)
sm.lockInGameUI(False, True)
sm.dispose()
