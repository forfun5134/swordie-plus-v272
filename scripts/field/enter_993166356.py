# Maple Road : Maple Tree Hill Flashback (993166356) - the grey flashback of the glowing leaf in Sugar's Suggestion (36304)
from net.swordie.ms.connection.packet.field import ScenePacket
from net.swordie.ms.world.field.fieldeffect import GreyFieldType
PARENT_QUEST = 36304
SNAIL_PARK = 20000
SELF_CLOSEABLE = 548
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.lockInGameUI(True, False)
sm.removeAdditionalEffect()
sm.zoomCamera(0, 1500, 0, -170, 240)
sm.blind(True, 255, 0, 0, 0, 0)
sm.forcedFlip(True)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction26.img/adventure/effect/7/0/1", False, 0, 0, 0, 500, False, -1, 255))
sm.setFieldGrey(GreyFieldType.Field, True)
sm.sendDelay(600)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(1500)
sm.showEffect("Effect/Direction26.img/adventure/effect/2", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(5000)
sm.onLayer(1000, "1_1", 0, 0, 0, "Effect/Direction26.img/adventure/illust/0", 4, True, -1, False)
sm.sendDelay(1500)
sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0##fc0xFFbfbfbf#(What WAS that shiny maple leaf...?)")
sm.sendDelay(1000)
sm.getChr().write(ScenePacket.illustrationShow("01", "Map/Effect2.img/BlackOut", False, 0, 0, 10000, 600, False, -1, 255))
sm.sendDelay(800)
sm.lockInGameUI(False, True)
sm.setQuestEx(PARENT_QUEST, "state", "1")
sm.warp(SNAIL_PARK)
sm.dispose()
