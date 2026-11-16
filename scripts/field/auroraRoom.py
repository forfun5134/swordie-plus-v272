# Forest of Peace : Aurora Great Temple Lodge (302040010)
PARAM_16 = 16
PARAM_17 = 17
ARIN_ON_MY_MIND = 32643
ARIN_ABOUT = 32644

sm.setSpeakerType(3)
if sm.hasQuest(ARIN_ON_MY_MIND):
    sm.setParam(PARAM_16)
    sm.sendNext("...? Where's the kid?\r\n\r\n#b(There is something on the bed.)#k")
elif sm.hasQuest(ARIN_ABOUT):
    sm.setParam(PARAM_17)
    sm.sendNext("Search for the kid. She can't have gotten very far.\r\n(Exit through the main gate of the temple and go to the end of Aurora High Forest.)")
sm.dispose()
