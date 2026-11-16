# Dry Road : Path Behind the Mine (874010031)
YAMANAKA_YUKIMORI = 9401186
BOX = 37
DEEP_SHAFT = 874010032
BLACK_HEART = 68559

if not sm.hasQuest(BLACK_HEART):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
yamanaka_yukimori = sm.sendNpcController(YAMANAKA_YUKIMORI, 825, 10)
sm.showNpcSpecialActionByObjectId(yamanaka_yukimori, "summon", 0)
sm.forcedFlip(True)
sm.zoomCamera(0, 1500, 0, 1110, 15)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(1000)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(YAMANAKA_YUKIMORI)
sm.sendNext("#face0#This way!")
sm.sendDelay(1000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(yamanaka_yukimori, False)
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.warp(DEEP_SHAFT)
sm.dispose()
