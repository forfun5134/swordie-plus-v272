# Golem's Temple : Francis's Hideout (874010028) - Touch of Chaos scene before the fight
BOX = 37
KANNA = 9131016
FRANCIS = 9130067
FIGHT_FIELD = 874010800
ZOOM_SCALE = 1500
ZOOM_X = 90
ZOOM_Y = 260
sm.lockInGameUI(True, False)
sm.zoomCamera(0, ZOOM_SCALE, 0, ZOOM_X, ZOOM_Y)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendNext("#face0#What's the point of hiding in an obvious spot like this...?")
sm.sendSay("#face1#Are you Francis?")
sm.setInnerOverrideSpeakerTemplateID(FRANCIS)
sm.sendSay("#face2#...?!")
sm.sendSay("#face2#Wh-what is it? An intruder?! Where did you come from? Hiya!")
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
sm.warpInstanceIn(FIGHT_FIELD, 0)
sm.dispose()
