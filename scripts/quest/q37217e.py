# Lethe story: [Lethe] Wayward Wolves. End
execfile("scripts/quest/_lethe_story.py")
STORY_EXP = 1808
CHIEF_STAN_SCENE = 3007139
QUEST_37217 = 37217

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CHIEF_STAN_SCENE)
sm.sendNext("#face0#Wolves, you say? Why yes, there were three strange wolves captured by the Explorer's Guild not long ago. I heard Athena Pierce led the mission herself!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(FEL)
sm.sendSay("#face0#C-Captured?!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CHIEF_STAN_SCENE)
sm.sendSay("#face0#Yes, yes. Don't be fooled, little imp. Despite what they tell you, explorers can do more than laze around and count clouds! Present company excluded of course, Lethe.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendSay("#face0#Are these three wolves still in captivity?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(CHIEF_STAN_SCENE)
sm.sendSay("#face0#I suppose... #bAthena Pierce#k at the #bBowman Instructional School#k will have the details for you. It's not the sort of thing a chief should be bothered with.")
sm.sendSay("#face0#Either way, I'm glad you're already looking for more work! I hope the other layabouts in your generation start following your example!")
sm.completeQuest(QUEST_37217)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37217, "exp", "give")
set_hints(("11", "h0"), ("12", "h1"), ("13", "h1"), ("14", "h0"), ("15", "h1"))
