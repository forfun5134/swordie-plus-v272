# Erda Torrent : Somewhere Deep Within Sol Erda (993217704)
from net.swordie.ms.connection.packet.field import ScenePacket
ARCANE_SYMBOL = 3006390
BOX_FLIP = 57
BOX = 37
MUTO = 3006391
BOX_CLOSEABLE = 36
GODDESS_OF_GRANDIS = 3006355
DEEP_WITHIN_SOL_ERDA = 993217485
NEXT_SYMBOL = 38620
SYMBOL_GATE = 2

arcane_symbol = 0


def finish():
    startNextSymbol(NEXT_SYMBOL)
    sm.lockInGameUI(False, True)
    sm.sendNpcController(arcane_symbol, False)
    sm.warp(DEEP_WITHIN_SOL_ERDA)


def skipped():
    if sm.isSceneSkipping():
        finish()
        sm.dispose()


execfile("scripts/quest/_sixthjob.py")
if SJ.regainBlocked(chr, SYMBOL_GATE) is not None:
    sm.warp(DEEP_WITHIN_SOL_ERDA, 0)
    sm.dispose()
SJ.regainSymbol(chr, SYMBOL_GATE)
sm.giveExp(SYMBOL_EXP)
sm.lockInGameUI(True, False)
sm.getChr().write(ScenePacket.sceneAlpha(255, 0))
sm.blind(True, 255, 0, 0, 0, 0)
sm.changeBGM("Bgm59/Tangled Nebula", 0, 0)
sm.zoomCamera(0, 1200, 0, -110, 200)
arcane_symbol = sm.sendNpcController(ARCANE_SYMBOL, -98, 247)
sm.showNpcSpecialActionByObjectId(arcane_symbol, "summon", 0)
sm.showNpcSpecialActionByObjectId(arcane_symbol, "special1", -1)
sm.setNpcAlphaByObjectId(arcane_symbol, 0, 0)
sm.forcedMove(False, 2)
sm.sendDelay(1200)
skipped()
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
skipped()
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Muto, are you okay?")
skipped()
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(MUTO)
sm.sendSay("#face0#...#h0#.")
skipped()
sm.sendSay("#face0#Muto remember. Muto make #h0# stronger. We always together.")
skipped()
sm.sendSay("#face1#Back with #h0#. Muto happy.")
skipped()
sm.sendSay("#face1#New power. Muto stronger now. Muto help for sure!")
skipped()
sm.sendDelay(200)
skipped()
sm.getChr().write(ScenePacket.illustrationShow("00", "Effect/direction35.img/6thSkill_story/effect/2", False, 0, 0, 20, 0, True, 1, 255))
sm.playSound("Sound/SoundEff.img/HofM/act2/Phan_appear", 100)
sm.sendDelay(900)
skipped()
sm.zoomCamera(2200, 1800, 2200, -124, 271)
sm.sendDelay(900)
skipped()
sm.setNpcAlphaByObjectId(arcane_symbol, 255, 1500)
sm.sendDelay(800)
skipped()
sm.forcedMove(False, 320)
sm.sendDelay(2000)
skipped()
sm.setNpcAlphaByObjectId(arcane_symbol, 0, 1200)
sm.sendDelay(1300)
skipped()
sm.playSound("Sound/SoundEff.img/Lara/light", 100)
sm.showEffect("Effect/Direction36.img/6thSkill_story/effect/1", 0, 0, 0, 0, 0, True, 0)
sm.sendDelay(2000)
skipped()
sm.playSound("Sound/SoundEff.img/ShootingStar/startEff", 100)
sm.sendDelay(1500)
skipped()
sm.showEffect("Effect/OnUserEff.img/emotion/oh", 0, 0, 0, 0, 0, True, 0)
sm.playSound("Sound/SoundEff.img/6thSkillStory/fallingSolErda_fall", 100)
sm.getChr().write(ScenePacket.illustrationShow("004", "Effect/direction35.img/6thSkill_story/effect/1/0", False, 0, 0, 20, 0, True, 1, 255))
sm.blind(True, 255, 0, 0, 0, 1700)
sm.sendDelay(2200)
skipped()
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(GODDESS_OF_GRANDIS)
sm.sendNext("#face0#So, were you able to recover another #bArcane Symbol#k?")
skipped()
sm.sendSay("#face0#This symbol's power has mingled with the #fc0xFFad90f0#Sol Erda#k.")
skipped()
sm.sendSay("#face0#Exactly what that means... well, it's too early to say.")
skipped()
sm.sendSay("#face0#Please be on your guard until all the Symbols are secured.")
skipped()
finish()
sm.dispose()
