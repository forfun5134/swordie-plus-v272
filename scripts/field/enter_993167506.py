# Port Road : Six Path Crossway (993167506): the way to Grandis (38806 To Pantheon)
from net.swordie.ms.connection.packet.field import ScenePacket
BOX_FLIP = 57
GREAT_TEMPLE_INTERIOR = 993167507
TO_PANTHEON = 38806

if not sm.hasQuest(TO_PANTHEON) or sm.hasQuestCompleted(TO_PANTHEON):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.zoomCamera(0, 1500, 0, -750, -950)
sm.sendDelay(1000)
sm.blind(False, 0, 0, 0, 0, 800)
sm.sendDelay(2000)
sm.showEffect("Effect/OnUserEff.img/emotionBalloon/noSpeak", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(1500)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Is this the Interdimensional Portal Neinheart mentioned...?")
sm.sendSay("Let's use the Interdimensional Portal to go to Grandis. ")
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/Direction38.img/helisium_2023/effect/0", False, 0, 0, 0, 300, True, 1, 255))
sm.sendDelay(800)
sm.lockInGameUI(False, True)
sm.warp(GREAT_TEMPLE_INTERIOR)
sm.dispose()
