# Empress Road : Somewhere in Ereve (993201401) - [Alliance] Mishaps in Ereve (23199), first scene
NEXT_SCENE = 993201402
OZ = 1541224
IRENA = 1541225
ECKHART = 1541226
HAWKEYE = 1541227
NEINHEART = 1541230
CYGNUS = 1541231
MIHILE = 3006475
BOX_FLIP_CLOSEABLE = 56
BOX_CLOSEABLE = 36
NEINHEART_SCENE = 3003651
BOX_FLIP = 57
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
oz = sm.sendNpcController(OZ, 388, -113)
sm.showNpcSpecialActionByObjectId(oz, "summon", 0)
irena = sm.sendNpcController(IRENA, -235, 30, False)
sm.showNpcSpecialActionByObjectId(irena, "summon", 0)
eckhart = sm.sendNpcController(ECKHART, -392, -129, False)
sm.showNpcSpecialActionByObjectId(eckhart, "summon", 0)
hawkeye = sm.sendNpcController(HAWKEYE, 290, 65)
sm.showNpcSpecialActionByObjectId(hawkeye, "summon", 0)
neinheart = sm.sendNpcController(NEINHEART, -109, 32, False)
sm.showNpcSpecialActionByObjectId(neinheart, "summon", 0)
cygnus = sm.sendNpcController(CYGNUS, -5, 31)
sm.showNpcSpecialActionByObjectId(cygnus, "summon", 0)
mihile = sm.sendNpcController(MIHILE, 216, 33)
sm.showNpcSpecialActionByObjectId(mihile, "summon", 0)
sm.zoomCamera(0, 2000, 0, -915, 113)
sm.sendDelay(800)
sm.zoomCamera(8000, 1000, 8000, 2, -81)
sm.sendDelay(400)
sm.forcedMove(False, 870)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1200)
sm.sendDelay(3500)
sm.flipNpcByObjectId(neinheart, True)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, neinheart, True, 0)
sm.sendDelay(2000)
sm.showFadeTransition(3000, 0, 3000)
sm.zoomCamera(0, 1700, 0, -77, 44)
sm.sendDelay(500)
sm.removeOverlapScreen(2000)
sm.sendDelay(2500)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.setColor(1)
sm.sendNext("What's happened to Ereve?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_SCENE)
sm.sendSay("#face0#Much has changed. But I'm grateful you're here now.")
sm.setParam(BOX_FLIP)
sm.sendSay("What happened?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_SCENE)
sm.sendSay("#face0#...It's a long story. Allow me to start from the beginning.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.warp(NEXT_SCENE)
