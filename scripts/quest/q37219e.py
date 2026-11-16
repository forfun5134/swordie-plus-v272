# Lethe story: [Lethe] Athena's Price. End
execfile("scripts/quest/_lethe_story.py")
STORY_EXP = 1808
BRUCE_SCENE = 3007145
QUEST_37219 = 37219

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BRUCE_SCENE)
sm.sendNext("#face0#Whoa, hold on! This place is dangerous, you can't just wander inside! Huh? Athena Pierce sent you?")
sm.sendSay("#face0#Whew. We were hoping someone would show up to help our investigation soon.")
sm.completeQuest(QUEST_37219)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37219, "exp", "give")
