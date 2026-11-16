# [Alliance] Mishaps in Ereve - start
NEINHEART = 1101002
PLAYER_SPEAKS = 2
SOMEWHERE_IN_EREVE = 993201401

sm.setSpeakerType(4)
sm.setSpeakerID(NEINHEART)
sm.sendNext("Hello, #h0#. I'm sorry to say that I bear bad news.")
sm.setParam(PLAYER_SPEAKS)
sm.sendSay("#bWhat happened?")
sm.setParam(0)
if sm.sendAskAccept2("...It's a long story, I'm afraid, and one best discussed in person. Please come to Ereve as soon as possible.\r\n\r\n#e#b(If you accept, you'll travel to Ereve.) "):
    sm.startQuest(parentID)
    if sm.hasQuest(parentID):
        sm.warp(SOMEWHERE_IN_EREVE)
sm.dispose()
