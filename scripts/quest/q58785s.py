# 58785 [Mushroom Shrine Tales] Kamaitachi's Plan - start
BOX_FLIP = 57
BOX = 37
KAMAITACHI = 9111003

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Hey, Kamaitachi! Do you have any ideas for drawing out this guardian hermit?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
sm.sendSay("#face0#Hmm... Well, we'll need bait. I'd suggest starting simple, with some \r\ndango. Or maybe some mochi? Man or beast, food is best way \r\nto get someone to open up!")
sm.setParam(BOX_FLIP)
sm.sendSay("...You're suggesting food?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
sm.sendSay("#face0#There's this delicious restaurant nearby, and they've got great \r\nreviews. I'm a regular there! Why don't you go pick something up?")
sm.setParam(BOX_FLIP)
sm.sendSay("Uh... what should I get?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
sm.sendSay("#face1#What about #i2022014# #t2022014#? It's sweet and really tasty. Why don't you \r\nbuy 2 for me while you're at it?")
sm.startQuest(parentID)
sm.dispose()
