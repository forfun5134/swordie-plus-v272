# 36544 [Dark Sea] What Hides in the Depths
BOX_CLOSEABLE = 36
EDEA = 2580061
EDEA_3007160 = 3007160
QUEST_ALERT = 1099
GRAND_STAIRCASE = 993218063

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#Grendel and I are certain that we can get inside the barrier without triggering any additional spells...")
sm.sendSay("#face0#But it's more than likely that once we're in, we'll have far more difficulty getting back out. This may be the point of no return.")
sm.setSpeakerType(4)
sm.setSpeakerID(EDEA_3007160)
if not sm.sendAskYesNo("#face0#Are you prepared? Then let us depart.\r\n\r\n#b(*Use the portal to venture into the depths of the Dark Sea.)"):
    sm.dispose()
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.warp(GRAND_STAIRCASE)
sm.dispose()
