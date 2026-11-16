# 26217 [Epic Dungeon] High Mountain - start
BOX_CLOSEABLE = 36
SELAZAR = 3006700

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SELAZAR)
sm.sendNext("#face0#Oho? You there. Can you step a little closer to me for a moment?")
sm.sendSay("#face0#Ah. My eye for greatness has done it again. You must be the Adversary! I've come all the way to Cernium just to meet you.")
sm.sendSay("#face0#Who am I, you ask?")
sm.sendSay("#face0#Why, I am Selazar, a wandering genius of songcraft that travels Grandis singing the truths and beauties of the world.")
sm.sendSay("#face0#I am Selazar!")
sm.sendSay("#face0#...")
sm.sendSay("#face0#I see the skepticism in your face, but worry not. I am no peddler.")
sm.sendSay("#face0#In truth, I possess a rather fascinating ability.")
sm.sendSay("#face0#I sing of the destiny of someone I know you're curious about. A future that has not yet come to pass. Something happening as we speak even!")
sm.sendSay("#face0#...")
sm.sendSay("#face0#Look. Nobody wants to hear my new ballad, and you're the only one with the patience to hear me out despite my pontificating.")
sm.sendSay("#face0#So speak to me again, and hear a story yet untold!")
sm.startQuest(parentID)
sm.dispose()
