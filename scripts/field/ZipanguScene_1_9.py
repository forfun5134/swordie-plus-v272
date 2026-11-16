# The Spiritwilds : Raccoon Hilltop (800020012)
TAKENO_KONOKO = 9111030
BOX = 37
TAKENO_KONOKO_9111001 = 9111001
BOX_FLIP_CLOSEABLE = 56
RACCOON_HILLTOP = 800020013
A_SENDING_OF_SPIRITS = 58727

if sm.hasQuestCompleted(A_SENDING_OF_SPIRITS):
    sm.dispose()
sm.completeQuestNoCheck(A_SENDING_OF_SPIRITS)
sm.lockInGameUI(True, False)
takeno_konoko = sm.sendNpcController(TAKENO_KONOKO, 805, -30)
sm.showNpcSpecialActionByObjectId(takeno_konoko, "summon", 0)
sm.showNpcSpecialActionByObjectId(takeno_konoko, "stand2", 0)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TAKENO_KONOKO_9111001)
sm.sendNext("#face0#Okay, I'll start the sending ceremony.")
sm.sendDelay(9000)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendNext("(Wow...)")
sm.sendDelay(3000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(takeno_konoko, False)
sm.lockInGameUI(False, True)
sm.warp(RACCOON_HILLTOP)
sm.dispose()
