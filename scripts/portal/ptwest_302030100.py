# Forest of Peace : Pitch-Black Forest 2 (302030100), west: the bat flocks once the gunshot was heard
PARAM_16 = 16
ARIN_RECORD = 32628
BAT_FLOCK_1 = 302030200
PITCH_BLACK_FOREST_1 = 302030000

if sm.getQuestEx(ARIN_RECORD, "bang1") == "1":
    sm.setSpeakerType(3)
    sm.setParam(PARAM_16)
    sm.sendNext("The monsters...?!\r\n\r\n#b(Eliminate all monsters in the field and move on.)#k")
    sm.systemMessage("All monsters must be eliminated before you can move to the next area.")
    sm.warpInstanceIn(BAT_FLOCK_1, 0)
else:
    sm.warp(PITCH_BLACK_FOREST_1, 1)
sm.dispose()
