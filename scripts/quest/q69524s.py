# 69524 [Quanah] The Battlesim
BOX = 37
ALTHEA = 9201880
QUEST_ALERT = 1099

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendNext("#face0##h0#, when you were looking around Quanah, did you notice that portal on the right side of the plaza? I bet you're curious where it leads.")
sm.sendSay("#face0#Well, when you reach Inspector Level #b5#k, come see me and I'll tell you about the next round of training.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.dispose()
