# Ereve : Path to the Empress (350012010)
NEINHEART = 1540451
GUPI = 1540454
DOLPI = 1540455
LEPI = 1540456
CYGNUS_SOLDIER = 1540461
CYGNUS_SOLDIER_1540462 = 1540462
CYGNUS_SOLDIER_1540463 = 1540463
RUN_FOR_YOUR_LIFE = 33152

if not sm.hasQuestCompleted(RUN_FOR_YOUR_LIFE):
    sm.changeBGM("Bgm00.img/Silence", 0, 0)
    neinheart = sm.sendNpcController(NEINHEART, 2098, -49)
    sm.showNpcSpecialActionByObjectId(neinheart, "summon", 0)
    gupi = sm.sendNpcController(GUPI, 870, 70)
    sm.showNpcSpecialActionByObjectId(gupi, "summon", 0)
    dolpi = sm.sendNpcController(DOLPI, 340, 70)
    sm.showNpcSpecialActionByObjectId(dolpi, "summon", 0)
    lepi = sm.sendNpcController(LEPI, 15, 70)
    sm.showNpcSpecialActionByObjectId(lepi, "summon", 0)
    soldier = sm.sendNpcController(CYGNUS_SOLDIER, 655, -64)
    sm.showNpcSpecialActionByObjectId(soldier, "summon", 0)
    soldier2 = sm.sendNpcController(CYGNUS_SOLDIER_1540462, -150, 60)
    sm.showNpcSpecialActionByObjectId(soldier2, "summon", 0)
    soldier3 = sm.sendNpcController(CYGNUS_SOLDIER_1540463, -350, 60)
    sm.showNpcSpecialActionByObjectId(soldier3, "summon", 0)
    sm.moveNpcByObjectId(neinheart, True, 2750, 150)
    sm.addPopUpSay(NEINHEART, 2000, "Follow me.", "")
    sm.setQuestEx(33128, "act1", "350012010")
    sm.completeQuestNoCheck(RUN_FOR_YOUR_LIFE)
sm.dispose()
