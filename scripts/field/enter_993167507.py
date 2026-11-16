# Pantheon : Great Temple Interior (993167507): arrival in Grandis, Fenelle (38806 To Pantheon)
from net.swordie.ms.connection.packet.field import ScenePacket
BOX_FLIP = 57
BOX_SHRINE = 45
FENELLE = 3000165
TEMPLE_INTERIOR = 400000001
TO_PANTHEON = 38806

if not sm.hasQuest(TO_PANTHEON) or sm.hasQuestCompleted(TO_PANTHEON):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.forcedMove(True, 1)
sm.zoomCamera(0, 1500, 0, 440, 0)
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction38.img/helisium_2023/effect/1", False, 0, 0, 0, 300, True, 1, 255))
sm.sendDelay(500)
sm.getChr().write(ScenePacket.illustrationRemove("00", 500))
sm.sendDelay(500)
sm.sendDelay(1000)
sm.forcedMove(True, 50)
sm.sendDelay(1000)
sm.showEffect("Effect/OnUserEff.img/emotionBalloon/noSpeak", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(3000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Is this... Grandis?")
sm.zoomCamera(2000, 1500, 2000, 300, 0)
sm.sendDelay(1500)
sm.setParam(BOX_SHRINE)
sm.setInnerOverrideSpeakerTemplateID(FENELLE)
sm.sendNext("#face0#You are correct. You must be from Maple World.")
sm.sendSay("#face0#I heard someone may come to help the Nova.")
sm.sendSay("#face0#My name is Fenelle... I'm a high priest of the Nova. Thank you for going through the portal and coming all the way here. I hope the relationship between the Nova and the Alliance will continue to thrive.")
sm.sendSay("#face0#We Nova left the capital, Heliseum, and have settled here in Pantheon. This is the great temple, where you'll find the Interdimensional Portal. So if you ever want to go back to Maple World, you can come here anytime. ")
sm.sendSay("#face0#Right. You must be here to see #bBeldar#k of the #bNova council#k. You'll find him outside. ")
sm.lockInGameUI(False, True)
sm.warp(TEMPLE_INTERIOR)
sm.dispose()
