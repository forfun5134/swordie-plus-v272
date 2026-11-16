# 68538 [Kanna] A New Home - start (3rd job)
KANNA = 9131016
SAKUNO = 9401178
KANNA_3RD_JOB = 4211
ONMYOUJI_MEDAL = 1142508
SOUL_MELTING_TALISMAN = 1354302
SILVER_BLOSSOM_EMBLEM = 1191102

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendNext("#face0#I received a letter from the Princess.")
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face0#Dear #b#h0##k, I hope this letter finds you well.")
sm.sendSay("#face0#I've heard many tales of your adventures. It sounds like you've regained much of your old strength, too.")
sm.sendSay("#face0#Our soldiers continue to trickle in to Honnou-ji from the dimensional shift that originally transported us here. #bShingen#k had the idea to create proper training facilities. He's been a great help with logistics.")
sm.sendSay("#face0#It's funny, but this place is starting to feel like home.")
sm.sendSay("#face0#I've prepared some equipment that you might find useful. I hope you come to visit us at Honnou-ji whenever you have a moment.")
sm.jobAdvance(KANNA_3RD_JOB)
sm.giveItem(ONMYOUJI_MEDAL)
sm.giveAndEquip(SOUL_MELTING_TALISMAN)
sm.giveAndEquip(SILVER_BLOSSOM_EMBLEM)
sm.startQuestNoCheck(parentID)
sm.completeQuest(parentID)
sm.dispose()
