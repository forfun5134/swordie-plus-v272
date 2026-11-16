# 69525 [Quanah] Healing Tree
BOX = 37
ALTHEA = 9201880
QUEST_ALERT = 1099

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendNext("#face1##h0#, how's your training going?")
sm.sendSay("#face0#We're nearly done with your inspector training. Thanks for sticking with it.")
sm.sendSay("#face0#When you reach Inspector Level #b10#k, come see me and I'll tell you about the final round of training.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.dispose()
