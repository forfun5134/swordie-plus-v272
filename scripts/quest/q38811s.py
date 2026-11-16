# 38811 [Heliseum] Edea and Piston 
BOX = 37
EDEA = 3001125
BOX_FLIP = 45
PISTON = 3001126

sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendNext("#face0#I can't believe you took them all out just like that! And confusing them by dropping right into the middle of their encampment was a stroke of brilliance... I heard the Maple Alliance only sent the best of the best, and here you are--living proof!")
sm.sendSay("#face0#Good to meet you. I'm the #bNova's Supreme Commander, Edea#k. But you can just call me Edea. And this is...")
sm.setParam(BOX_FLIP)
sm.setInnerOverrideSpeakerTemplateID(PISTON)
sm.sendSay("#face0#I'm #bChief Knight Piston#k! Looking forward to working with you!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(EDEA)
sm.sendSay("#face0#Thank you for your help. Beldar informed me that you'll be joining us for Operation Free Heliseum.")
sm.sendSay("#face0#Let me get you up to date on the situation at HQ. ")
sm.startQuest(parentID)
sm.lockInGameUI(False, True)
sm.completeQuest(parentID)
sm.dispose()
