# Forest of Peace : Aurora Great Temple Lobby (302040000), east: the White Mage's laboratory is locked
PARAM_17 = 17
OMEN_PIECE = 32638
ARIN_RECORD = 32628

sm.setSpeakerType(3)
sm.setParam(PARAM_17)
if sm.hasQuest(OMEN_PIECE):
    sm.sendNext("So this is the White Mage's laboratory...")
    sm.sendSay("(The White Mage isn't here. He must be on a break. Ask someone else about his whereabouts.)")
    sm.setQuestEx(ARIN_RECORD, "nothere ", "1")
else:
    sm.sendSayOkay("#b(This is the White Mage's laboratory. But the doors are locked.)#k")
sm.dispose()
