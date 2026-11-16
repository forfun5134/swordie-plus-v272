# Lion King's Castle: First Tower door
DOOR_LOCKED_BOX = 16
BOX_NPC = 4
LION_CASTLE_ENTERING = 1551
KEY_TO_THE_FIRST_TOWER = 1552
CASTLE_RAMPARTS_2 = 211060300
J = 2161022

if sm.hasQuestCompleted(KEY_TO_THE_FIRST_TOWER):
    sm.setSpeakerType(8)
    sm.setParam(BOX_NPC)
    sm.setInnerOverrideSpeakerTemplateID(J)
    sm.sendNext("I've opened the door. Let's head in.")
    sm.setQRValue(KEY_TO_THE_FIRST_TOWER, "door", "1")
    sm.warp(CASTLE_RAMPARTS_2, 2)
else:
    if sm.hasQuest(LION_CASTLE_ENTERING) and sm.getQRValue(LION_CASTLE_ENTERING, "quest") != "1":
        sm.setQRValue(LION_CASTLE_ENTERING, "quest", "1")
    sm.setSpeakerType(8)
    sm.setParam(DOOR_LOCKED_BOX)
    sm.sendNext("#b(The tower door appears to be locked. Discuss the situation with J.)")
sm.dispose()
