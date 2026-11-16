# Empress Road : Somewhere in Ereve (993201403) - [Alliance] Mishaps in Ereve (23199), third scene
from net.swordie.ms.world.field.fieldeffect import GreyFieldType
NEXT_SCENE = 993201404
BOX_CLOSEABLE = 36
NEINHEART = 3003651
BOX_FLIP_CLOSEABLE = 56
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.setFieldGrey(GreyFieldType.Field, True)
sm.hideUser(True)
sm.zoomCamera(0, 1300, 0, 391, 50)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1800)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#While the Knights were absent, #rDamien, a Demon with an eyepatch#k, attacked Ereve. And in consequence... #rShinsoo passed away... and Alicia, the World Tree, was kidnapped.")
sm.setParam(BOX_FLIP_CLOSEABLE)
sm.sendSay("...!!!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#...But by a stroke of fortune, in that moment the Empress's power #bawakened#k.")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.hideUser(False)
sm.warp(NEXT_SCENE)
