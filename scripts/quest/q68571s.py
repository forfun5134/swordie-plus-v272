# 68571 [Kanna] Summon Tengu - start
TENGU = 9402435
ONI = 9402434
NPC_LINE = 37
PLAYER_LINE = 57

def say(speaker, text):
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PLAYER_LINE if speaker == 0 else NPC_LINE)
    sm.sendSay(text)

sm.setSpeakerType(3)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(TENGU)
sm.setParam(NPC_LINE)
sm.sendNext("#face1#Kanna. I'm relieved to see you alive and well.\r\nThe severance of our communion was a surprise, but I detected a faint thread of mana connecting us, so I trusted and waited.")
say(0, "Thank you, Tengu, for responding so quickly to my call.")
say(TENGU, "#face1#Of course. As you have upheld the terms of our contract, so shall I.")
say(TENGU, "#face0#But this world...is not Hinomaru.")
say(TENGU, "#face0#Well, it is of no concern.\r\nWherever you may go, so long as there's a battlefield where I may test my strength, I will be satisfied.")
say(ONI, "#face7#You're late, crow! Ahahaha!\r\nKanna summoned ME first--so you should know your place!")
say(TENGU, "#face2#Hmm... Kanna, may I shoot Oni?")
say(ONI, "#face2#Wha--!?? Try it! You'd need another quiver to stop me before I clubbed it!")
say(TENGU, "#face6#Just say the word, Kanna.\r\nI'll prove that I'm far more useful than this impetuous brat.")
say(ONI, "#face2#Brat?! Is that a jab at my height?!")
say(0, "Hehe... It's good to see the two of you getting along.")
say(TENGU, "#face6#...I fear that you have misunderstood my intent. But at the same time...I won't deny it.")
say(TENGU, "#face6#The burden of Oni's company is marginally alleviated by the pleasure of fighting at her side.")
say(ONI, "#face4#Wh-wha? What are you playing at, Tengu?!")
say(TENGU, "#face6#Of course, it would have been even more pleasing to see you across a battlefield.")
say(0, "It reassuring to have you both with me again. \r\nI'm glad you'll have my back.")
say(TENGU, "#face1#Of course, Kanna.")
say(ONI, "#face3#Yeah! You can count on me!")
sm.startQuestNoCheck(parentID)
sm.completeQuest(parentID)
sm.systemMessage("Use the [Commune] skill to speak with Tengu.")
sm.dispose()
