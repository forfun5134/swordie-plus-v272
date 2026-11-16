# Ereve : Empress's Room (350012000)
NEINHEART = 1540451
CYGNUS_SOLDIER = 1540461
CYGNUS_SOLDIER_1540462 = 1540462
TEN_BOOGIES = 33137
RUN_FOR_YOUR_LIFE = 33152
PATH_TO_THE_EMPRESS = 350012010

if not sm.hasQuestCompleted(TEN_BOOGIES) or sm.hasQuestCompleted(RUN_FOR_YOUR_LIFE):
    sm.dispose()
sm.lockInGameUI(True, False)
neinheart = sm.sendNpcController(NEINHEART, -1881, -350)
sm.showNpcSpecialActionByObjectId(neinheart, "summon", 0)
cygnus_soldier = sm.sendNpcController(CYGNUS_SOLDIER, -1781, -350)
sm.showNpcSpecialActionByObjectId(cygnus_soldier, "summon", 0)
cygnus_soldier2 = sm.sendNpcController(CYGNUS_SOLDIER_1540462, -1681, -350)
sm.showNpcSpecialActionByObjectId(cygnus_soldier2, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.moveCamera(False, 2000, -2059, -1450)
sm.playExclSoundWithDownBGM("SoundEff.img/blackHeaven/signal_l", 100)
sm.sendDelay(502)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.moveCamera(False, 150, -2059, -250)
sm.sendDelay(2000)
sm.sendDelay(6200)
sm.playSound("Sound/SoundEff.img/blackHeaven/text", 100)
sm.createFieldTextEffect("#fs18#Four days before the operation   #fs15#Ereve, island of the Empress", 100, 2200, 6, -50, -50, 1, 4, 0, 0, 0)
sm.sendDelay(5000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.sendNpcController(neinheart, False)
sm.sendNpcController(cygnus_soldier, False)
sm.sendNpcController(cygnus_soldier2, False)
sm.warp(PATH_TO_THE_EMPRESS)
sm.dispose()
