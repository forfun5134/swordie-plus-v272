# Lethe story: [Lethe] To Maple World. End
execfile("scripts/quest/_lethe_story.py")
STORY_EXP = 6991
QUEST_37215 = 37215

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendNext("#face0##fc0xFFbfbfbf#(Are all worlds so divergent in aspect\r\nas Maple World and dark Tynerum are?)")
sm.sendSay("#face0##fc0xFFbfbfbf#(I'm shocked they see the need for weapons here.)")
sm.sendSay("#face3##fc0xFFbfbfbf#(I hope my rampant vassals have not caused\r\ntoo much disruption to this peaceful place.\r\nFel's mischief should be easily contained...\r\nbut the others...)")
sm.completeQuest(QUEST_37215)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37215, "exp", "give")
