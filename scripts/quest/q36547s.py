# 36547 [Dark Sea] Blood in the Water
BOX_CLOSEABLE = 36
GRENDEL_THE_REALLY_OLD = 2580062
GRENDEL_THE_REALLY_OLD_3007164 = 3007164
QUEST_ALERT = 1099
AZURE_RUINS = 993218070

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(GRENDEL_THE_REALLY_OLD)
sm.sendNext("#face0#I fear that Edea and Brighton have come under attack.")
sm.sendSay("#face0#If we don't hurry, the illusions here may swallow them whole.")
sm.setSpeakerType(4)
sm.setSpeakerID(GRENDEL_THE_REALLY_OLD_3007164)
if not sm.sendAskYesNo("#face0#Go on ahead, Adversary... There's no point in letting these old knees slow you down. I'll be right behind you, or as close behind as I can manage."):
    sm.dispose()
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.warp(AZURE_RUINS)
sm.dispose()
