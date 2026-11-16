# 58761 [Mushroom Shrine Tales] The Irresistible Platinum Pog - start
BOX_FLIP = 57
BOX = 37
IZUNA = 9111007
GUARDIAN_S_CAVE = 800023009

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(This won't do... Wait, what about that toy from Tengu?)")
sm.sendSay("Izuna!")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendSay("#face0#...What?")
sm.completeQuestNoCheck(parentID)
sm.warp(GUARDIAN_S_CAVE)
sm.dispose()
