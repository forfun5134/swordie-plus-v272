# Empress Road : Somewhere in Ereve (993201402) - [Alliance] Mishaps in Ereve (23199), second scene
from net.swordie.ms.world.field.fieldeffect import GreyFieldType
NEXT_SCENE = 993201403
OZ = 1541224
IRENA = 1541225
ECKHART = 1541226
HAWKEYE = 1541227
NEINHEART = 1541230
CYGNUS = 1541231
MIHILE = 3006475
BOX_CLOSEABLE = 36
NEINHEART_3003651 = 3003651
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1400, 0, 220, 170)
sm.hideUser(True)
oz = sm.sendNpcController(OZ, 330, 97)
sm.showNpcSpecialActionByObjectId(oz, "summon", 0)
irena = sm.sendNpcController(IRENA, 255, 97, False)
sm.showNpcSpecialActionByObjectId(irena, "summon", 0)
eckhart = sm.sendNpcController(ECKHART, 180, 97, False)
sm.showNpcSpecialActionByObjectId(eckhart, "summon", 0)
hawkeye = sm.sendNpcController(HAWKEYE, 110, 97)
sm.showNpcSpecialActionByObjectId(hawkeye, "summon", 0)
neinheart = sm.sendNpcController(NEINHEART, 545, 97, False)
sm.showNpcSpecialActionByObjectId(neinheart, "summon", 0)
cygnus = sm.sendNpcController(CYGNUS, 480, 97)
sm.showNpcSpecialActionByObjectId(cygnus, "summon", 0)
mihile = sm.sendNpcController(MIHILE, 400, 97)
sm.showNpcSpecialActionByObjectId(mihile, "summon", 0)
sm.setFieldGrey(GreyFieldType.Field, True)
sm.moveNpcByObjectId(oz, True, 200, 100)
sm.moveNpcByObjectId(irena, True, 200, 100)
sm.moveNpcByObjectId(eckhart, True, 200, 100)
sm.moveNpcByObjectId(hawkeye, True, 200, 100)
sm.moveNpcByObjectId(neinheart, True, 200, 100)
sm.moveNpcByObjectId(cygnus, True, 200, 100)
sm.moveNpcByObjectId(mihile, True, 200, 100)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1800)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART_3003651)
sm.sendNext("#face0#A conference for the Alliance was held on Victoria Island, rather than in Ereve. Of course, the Cygnus Knights were on hand to escort the Empress. ")
sm.sendSay("#face0#Even then, we had no notion that something like this would occur.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.hideUser(False)
sm.warp(NEXT_SCENE)
