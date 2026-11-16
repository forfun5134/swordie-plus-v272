# 69521 [Quanah] Libae's Supercharged Weapons
BOX = 37
ALTHEA = 9201880
QUEST_ALERT = 1099

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendNext("#face0#Before I go into the explanation, how about a quick warm-up?")
sm.sendSay("#face0#Use the far left portal to go to #b#m693106101##k, defeat 3 #b#o9602786##k enemies, then talk to me again.")
sm.setQuestEx(QUEST_ALERT, "qid", str(parentID))
sm.startQuest(parentID)
sm.dispose()
