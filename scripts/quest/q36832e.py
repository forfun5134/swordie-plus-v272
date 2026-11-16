# 36832 [Ren] For What Ails You - end
REN = 3006670
RHENOS = 3006680
MYSTICAL_ELIXIR = 4037403
SOMEWHERE_IN_VALLORA_993267328 = 993267328

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(RHENOS)
sm.sendNext("#face0#Ah, the sword master from the Traveler's Guild. Welcome back! I've kept the elixir safe for you--as promised! Are you ready to purchase it, or is there another deal you'd like to strike?")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face0#The elixir. Here, 100 tokens.")
sm.setInnerOverrideSpeakerTemplateID(RHENOS)
sm.sendSay("#face0#My word. You've already gathered 100 guild tokens? Astounding.")
sm.sendSay("#face0#A more ruthless man than I would rue that he had not demanded a higher price from you... But I'm glad that your partner will have the medicine they need. Here you are. Take the elixir with my blessings.")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face1#...Thank you. Truly.")
sm.setInnerOverrideSpeakerTemplateID(RHENOS)
sm.sendSay("#face0#Haha, no need to thank me! Some riches in this world are little worth their actual cost. Someday, my children will wonder how I made my fortune, and I won't be ashamed to meet their eyes.")
sm.sendSay("#face0#I hope your partner recovers, from the bottom of my heart.")
sm.completeQuest(parentID)
sm.addLevel(2)
sm.giveItem(MYSTICAL_ELIXIR)
sm.warp(SOMEWHERE_IN_VALLORA_993267328)
sm.dispose()
