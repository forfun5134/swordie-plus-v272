# 1438 Chiefs of El Nath
ATHENA_PIERCE = 1012100
QUEST_ALERT = 1099
CHIEF_S_RESIDENCE = 211000001

sm.setSpeakerType(4)
sm.setSpeakerID(ATHENA_PIERCE)
sm.sendNext("You heard that voice again? Ah, your energy seems even stronger now. It's time for you to take another step forward.")
if sm.sendAskAccept2("There's someone who can help you. I can send you to them now if you want. What do you say?"):
    sm.sendNext("Go find Rene. Tell her I sent you, and she'll know what to do.")
    sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
    sm.startQuest(parentID)
    sm.warp(CHIEF_S_RESIDENCE)
sm.dispose()
