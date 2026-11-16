# Map 874010038 (unnamed in the data)
ROCA = 1103001
BOWMAN_INSTRUCTIONAL_SCHOOL = 100000201
ATHENA_PIERCE_S_PROMISE = 68557
THE_FIRST_OF_MANY = 68558

if not sm.hasQuestCompleted(ATHENA_PIERCE_S_PROMISE) or sm.hasQuestCompleted(THE_FIRST_OF_MANY):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.hideUser(True)
roca = sm.sendNpcController(ROCA, 5860, 440)
sm.showNpcSpecialActionByObjectId(roca, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.sendDelay(1000)
sm.zoomCamera(2000, 1500, 2000, 5680, 465)
sm.sendDelay(2000)
sm.showEffect("Effect/OnUserEff.img/emotionBalloon/noSpeak", 0, 0, 0, 0, roca, True, 0)
sm.sendDelay(2000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(roca, False)
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.warp(BOWMAN_INSTRUCTIONAL_SCHOOL)
sm.dispose()
