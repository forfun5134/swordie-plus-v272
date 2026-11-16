# Forest of Peace : Forest of Peace Bat Flock 3 (302030400), next00
PARAM_17 = 17
ENCOUNTER_WITH_THE_WHITE_MAGE = 302090300

if not sm.hasMobsInField():
    sm.setSpeakerType(3)
    sm.setParam(PARAM_17)
    sm.sendNext("Urgh, I shouldn't have left that kid alone!\r\n(You hear gunshots. Keep moving.)")
    sm.warpInstanceOut(ENCOUNTER_WITH_THE_WHITE_MAGE, 0)
sm.dispose()
