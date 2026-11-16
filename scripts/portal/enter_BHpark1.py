# Portal script enter_BHpark1.
# Unknown Sky Night Sky: Gupi asks if the captain is ready, the title card plays and the squad drops into Black Wings Den 1.
BOX = 37
GUPI = 1540502
BLACK_WINGS_DEN_1 = 350011100

sm.setSpeakerType(8)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GUPI)
selection = sm.sendNext("Captain, shall we? \r\n#b#L0#Let's go. #l\r\n#L1#Wait.#l")
if selection != 0:
    sm.dispose()
sm.lockInGameUI(True, False)
sm.changeBGM("Bgm00/Silence", 0, 0)
sm.sendDelay(500)
sm.playExclSoundWithDownBGM("SoundEff.img/blackHeaven/secretmission3", 100)
sm.hideUser(True)
sm.sendDelay(3000)
sm.blind(True, 155, 0, 0, 0, 2000)
sm.sendDelay(500)
sm.sendDelay(1000)
sm.onLayer(1500, "00", 0, 0, 12, "Map/Effect2.img/blackHeaven/title1", 4, False, -1, False)
sm.sendDelay(7000)
sm.playExclSoundWithDownBGM("SoundEff.img/blackHeaven/signal_s", 100)
sm.offLayer(1500, "00", False)
sm.hideUser(False)
sm.lockInGameUI(False, True)
sm.warp(BLACK_WINGS_DEN_1)
sm.dispose()
