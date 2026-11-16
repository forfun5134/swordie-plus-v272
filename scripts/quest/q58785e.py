# 58785 [Mushroom Shrine Tales] Kamaitachi's Plan - end
BOX_FLIP = 57
BOX = 37
KAMAITACHI = 9111003

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Kamaitachi, I bought the #t2022014#.")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(KAMAITACHI)
sm.sendSay("#face1#Excellent! Brawns is one mean chef!")
sm.completeQuest(parentID)
sm.dispose()
