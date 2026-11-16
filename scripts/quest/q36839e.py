# 36839 [Ren] A Wanderer Once More - end
ATHENA_PIERCE = 3001138
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
sm.sendNext("#face0#Welcome to the Bowman Instructional School. Is there something I can help you with, or are you here as an adventurer?")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7#I...am an adventurer from Grandis. I was told to speak with you.")
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
sm.sendSay("#face0#An adventurer from another world! We're seeing more of you every day... I'm glad word is spreading that you should check in here! And since you are, can I assume that you wish to help the people of this world?")
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendSay("#face7#Yes.")
sm.setInnerOverrideSpeakerTemplateID(ATHENA_PIERCE)
sm.sendSay("#face0#Then you came to the right place. Each day, the number of people in need of an adventurer's help rises.")
sm.sendSay("#face0#As to where you could be of most use... Let me see... How about the #bRiena Strait#k? I hear that a new problem has cropped up...")
sm.sendSay("#face0#Wherever your journey takes you, I hope it will prove fruitful.\r\n\r\n#r(* You can accept the quest through the light bulb on the left or through the Maple Guide.)")
sm.completeQuest(parentID)
sm.dispose()
