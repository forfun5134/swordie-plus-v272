# Guild Castle : Duke Dylan Castle Lobby (870001000) - the first time in after Jack's briefing, you decide to look for the office
QUEST = 66652
STORY = 66704
BOX_FLIP = 57

if sm.hasQuest(QUEST) and sm.getQuestEx(STORY, "door") == "0":
    sm.setSpeakerType(3)
    sm.setParam(BOX_FLIP)
    sm.setColor(1)
    sm.sendNext("We should find the Lobby first. Shall we go to the second floor?")
sm.dispose()
