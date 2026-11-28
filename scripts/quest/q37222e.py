# Lethe story: [Lethe] Community Service. End
execfile("scripts/quest/_lethe_story.py")
BRUCE_LETTER = 4037500
STORY_EXP = 117253
ATHENA_PIERCE = 3001138
QUEST_37222 = 37222

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
sm.sendNext("#face0#Welcome back, Lethe. Oh, a letter from Bruce? Allow me to read it.")
sm.sendSay("#face0#Interesting... The golems were contaminated by a strange magic, which you were able to disperse.")
sm.sendSay("#face0#I knew you were kind and capable...but I had no idea you were a talented magician as well. Consider me impressed.")
sm.sendSay("#face0#If you don't mind me asking, why are you on this journey to tame misbehaved monsters? Are you just doing it out of the kindness of your heart?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(FEL)
sm.sendSay("#face3#Misbehaved?! I'm the picture of a perfect vassal!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(lethe())
sm.sendSay("#face0#Fel.\r\nYou have it right, Athena. You might say I...have an fondness for problem children.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(FEL)
sm.sendSay("#face2#But not me, right? You're talking about Haezel--right?!")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
sm.sendSay("#face2#I see. Well, I can't say I understand why, but it's an admirable thing to do. I hope you can whip these wolves into shape.")
sm.sendSay("#face2#Good luck on your adventures, Lethe.")
sm.completeQuest(QUEST_37222)
sm.giveExp(STORY_EXP)
sm.setQuestEx(QUEST_37222, "exp", "give")
sm.consumeItem(BRUCE_LETTER, 1)
