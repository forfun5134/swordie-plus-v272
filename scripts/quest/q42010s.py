# 42010 [Tower of Oz] Into the Tower - start
ALICIA_S_SOUL = 2540000
TOWER_LOBBY = 992000080

sm.setSpeakerType(4)
sm.setSpeakerID(ALICIA_S_SOUL)
if sm.sendAskAccept2("I'll explain how to explore the Tower of Oz, if you're ready to listen."):
    sm.startQuest(parentID)
    sm.warp(TOWER_LOBBY)
sm.dispose()
