# Lion King's Castle: Third Tower door
BOX_NPC = 4
KEY_TO_THE_THIRD_TOWER = 1554
CASTLE_RAMPARTS_4 = 211060700
J = 2161022

if sm.hasQuestCompleted(KEY_TO_THE_THIRD_TOWER):
    sm.setSpeakerType(8)
    sm.setParam(BOX_NPC)
    sm.setInnerOverrideSpeakerTemplateID(J)
    sm.sendNext("I opened the third door, too. Let's keep going.")
    sm.setQRValue(KEY_TO_THE_THIRD_TOWER, "door", "1")
    sm.warp(CASTLE_RAMPARTS_4, 1)
sm.dispose()
