# Explorer Cutscene : Edge of the Forest 1 (993166030). Suspicious Adventurer (36331): the player spots Tess and
# follows him to Where the Forest Starts. Tess's Past (36332): Tess tells how his father came back from the Rocky
# Mountain Area, then on to the Tent Dwelling.
SUSPICIOUS_ADVENTURER = 36331
TESS_S_PAST = 36332
TESS = 1541023
BOX = 37
SELF = 549
PLAYER = sm.getExplorerStorySpeaker()
WHERE_THE_FOREST_STARTS = 101010100
TENT_DWELLING = 993166031


def spot_tess():
    sm.lockInGameUI(True, False)
    sm.removeAdditionalEffect()
    sm.blind(True, 255, 0, 0, 0, 0)
    sm.teleportInScene(-516, 1568)
    tess = sm.sendNpcController(TESS, -768, 1074)
    sm.showNpcSpecialActionByObjectId(tess, "summon", 0)
    sm.forcedFlip(True)
    sm.zoomCamera(0, 1500, 0, -516, 1568)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(1400)
    sm.zoomCamera(3000, 2000, 3000, -754, 1100)
    sm.sendDelay(3000)
    sm.setSpeakerType(3)
    sm.setParam(SELF)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendNext("#face0#Tess!")
    sm.showEffect("Effect/OnUserEff.img/emotion/what", 0, 0, 0, 0, tess, True, 0)
    sm.flipNpcByObjectId(tess, False)
    sm.sendDelay(500)
    sm.lockInGameUI(False, True)
    sm.sendNpcController(tess, False)
    sm.warp(WHERE_THE_FOREST_STARTS)


def fathers_return():
    sm.lockInGameUI(True, False)
    sm.removeAdditionalEffect()
    sm.blind(True, 255, 0, 0, 0, 0)
    tess = sm.sendNpcController(TESS, -768, 1074, False)
    sm.showNpcSpecialActionByObjectId(tess, "summon", 0)
    sm.forcedFlip(True)
    sm.zoomCamera(0, 2000, 0, -654, 1177)
    sm.sendDelay(500)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2500)
    sm.setSpeakerType(3)
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(TESS)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/9", 100)
    sm.sendNext("#face9#My father said he felt like his heart was burning.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/10", 100)
    sm.sendSay("#face9#It was like a thirst he'd never felt before...")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/11", 100)
    sm.sendSay("#face9#He managed to drag himself back to camp...")
    sm.sendDelay(1500)
    sm.playSound("Sound/SoundEff.img/blackHeaven/secretmission3", 60)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/12", 100)
    sm.sendNext("#face9#...where he found out what happened to my mother.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/13", 100)
    sm.sendSay("#face9#He held my newborn sister close, crying the whole time.")
    sm.zoomCamera(900, 2000, 900, -674, 1177)
    sm.moveNpcByObjectId(tess, True, 5, 100)
    sm.sendDelay(1500)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/14", 100)
    sm.sendNext("#face9#Even after all these hundreds of years, I still remember his face.")
    sm.zoomCamera(900, 2000, 900, -654, 1177)
    sm.moveNpcByObjectId(tess, False, 5, 100)
    sm.sendDelay(1500)
    sm.setParam(SELF)
    sm.setInnerOverrideSpeakerTemplateID(PLAYER)
    sm.sendNext("#face0#And you said you lost him right after that?")
    sm.setParam(BOX)
    sm.setInnerOverrideSpeakerTemplateID(TESS)
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/16", 100)
    sm.sendSay("#face9#Mmm. He called Athena Pierce and me together, told us about the man in black, and his curse, and the journal. He said it all happened in the Rocky Mountain Area, called Perion these days.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/17", 100)
    sm.sendSay("#face9#And then, before we could do anything about it, he dropped dead right then and there.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/18", 100)
    sm.sendSay("#face9#And the brand on his face just faded away.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/19", 100)
    sm.sendSay("#face9#Of course, my first impulse was to go hunt down the man in black, but I couldn't. Not then.")
    sm.playExclSoundWithDownBGM("Voice6.img/adventure/32/20", 100)
    sm.sendSay("#face9#Kyrin had just been born, and I was her only family. But...")
    sm.blind(True, 255, 0, 0, 0, 1500)
    sm.sendDelay(2000)
    sm.lockInGameUI(False, True)
    sm.sendNpcController(tess, False)
    sm.warp(TENT_DWELLING)


if sm.hasQuest(SUSPICIOUS_ADVENTURER):
    spot_tess()
elif sm.hasQuestCompleted(SUSPICIOUS_ADVENTURER) and not sm.hasQuestCompleted(TESS_S_PAST):
    fathers_return()
sm.dispose()
