# 36844 [Ren] With Open Eyes - Mu Gong at the top of the Back Alley of Mu Lung Training Center
MU_GONG = 2091007
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(MU_GONG)
sm.sendNext("#face0#Hmmm? Judging by that blade at your side, I think I would have heard you climbing up the usual way... Who are you, stranger? Why have you come here through the back alley?")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7##fc0xFFbfbfbf#(I should tell him how I've learned everything I can from the manual my master left me...and yet feel like I still have room to grow. Perhaps he'll know something in Maple World that can help me.)")
sm.setInnerOverrideSpeakerTemplateID(MU_GONG)
sm.sendSay("#face0#I see... You wish to learn, but see no clear path to do so. And yet it's clear to me that you are on the cusp of enlightenment.")
sm.sendSay("#face0#Your mastery of the blade has reached the pinnacle of what you can learn from others. Now you must take the strength you've found in the world, and make it your own.")
sm.sendSay("#face0#Think on how you climbed to the top of the dojo...and ask yourself--is the path others have traveled the one most suited to your journey?")
return_record = sm.getQRValue(parentID) or "rMap=" + str(sm.getReturnField())
sm.setQRValue(parentID, return_record + (";" if "say=1" in return_record else ";say=1;") + "NpcSpeech=20910071")
sm.dispose()
