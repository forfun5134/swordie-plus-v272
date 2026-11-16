# Barrier Between Worlds : Somewhere in the Barrier Between Worlds (993217497)
from net.swordie.ms.client.character.hexa import SixthJobQuest as SJ
from net.swordie.ms.connection.packet.field import ScenePacket
ELWIN = 3006352
LILY = 3006351
GRENDEL_THE_REALLY_OLD = 3006353
BOX = 37
BOX_FLIP = 57
A_NEW_AGE = 38609
DEEP_WITHIN_SOL_ERDA = 993217485

elwin = 0
lily = 0
grendel_the_really_old = 0


def finish():
    sm.lockInGameUI(False, True)
    sm.sendNpcController(elwin, False)
    sm.sendNpcController(lily, False)
    sm.sendNpcController(grendel_the_really_old, False)
    SJ.leave(chr)


def skipped():
    if sm.isSceneSkipping():
        finish()
        sm.dispose()


if not sm.hasQuestCompleted(A_NEW_AGE):
    sm.warp(DEEP_WITHIN_SOL_ERDA, 0)
    sm.dispose()
sm.lockInGameUI(True, False)
sm.getChr().write(ScenePacket.sceneAlpha(255, 0))
sm.blind(True, 255, 0, 0, 0, 0)
elwin = sm.sendNpcController(ELWIN, 85, 0)
sm.showNpcSpecialActionByObjectId(elwin, "summon", 0)
lily = sm.sendNpcController(LILY, -85, 0)
sm.showNpcSpecialActionByObjectId(lily, "summon", 0)
grendel_the_really_old = sm.sendNpcController(GRENDEL_THE_REALLY_OLD, 290, 0)
sm.showNpcSpecialActionByObjectId(grendel_the_really_old, "summon", 0)
sm.forcedInput(4)
sm.zoomCamera(0, 1600, 0, 0, 300)
sm.sendDelay(2000)
skipped()
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ELWIN)
sm.sendNext("#face1#Hey, #h0#! Snap out of it! ")
skipped()
sm.sendDelay(1500)
skipped()
sm.sendNext("#face0#Try shaking them a little. See if that helps.")
skipped()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(LILY)
sm.sendSay("#face3#Hold on a second!")
skipped()
sm.blind(False, 0, 0, 0, 0, 100)
sm.getChr().write(ScenePacket.illustrationShow("02", "Effect/Direction36.img/6thSkill_story/effect/4", False, 0, 0, 100, 0, True, 1, 255))
sm.sendDelay(2500)
skipped()
sm.changeBGM("Bgm52/Borderless", 0, 0)
sm.sendDelay(3000)
skipped()
sm.sendDelay(500)
skipped()
sm.forcedInput(0)
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(800)
skipped()
sm.forcedFlip(True)
sm.sendNext("#face5##h0#! You're up. ")
skipped()
sm.forcedFlip(False)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ELWIN)
sm.sendSay("#face2#Hey, what happened? Where'd all that Purple Erda go?")
skipped()
sm.sendSay("#face2#I thought that big one was about to fall on us...")
skipped()
sm.sendSay("#face2#But now everything's back to normal.  ")
skipped()
sm.setParam(BOX_FLIP)
sm.sendSay("What we saw were the #fc0xFFad90f0#Sol Erda#k. ")
skipped()
sm.sendSay("When Maple World and Grandis came together, they... 'came loose' is one way to put it, and they didn't mesh with the other Erdas at first. ")
skipped()
sm.sendSay("But it's all been straightened out now.")
skipped()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ELWIN)
sm.sendSay("#face2#Um...")
skipped()
sm.setParam(BOX_FLIP)
sm.sendSay("That's the short version. I'll fill everybody in.")
skipped()
sm.sendSay("What happened with the world....")
skipped()
sm.sendSay("Who I met...")
skipped()
sm.zoomCamera(2500, 1400, 2500, 0, -32)
sm.sendDelay(2000)
skipped()
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
skipped()
sm.sendDelay(500)
skipped()
finish()
sm.dispose()
