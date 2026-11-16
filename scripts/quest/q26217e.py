# 26217 [Epic Dungeon] High Mountain - end
BOX_CLOSEABLE = 36
SELAZAR = 3006700

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SELAZAR)
sm.sendNext("#face0#Good. Now talk to me again, and I'll let you depart for High Mountain!")
sm.sendSay("#face0#I'm always here. Come to me at any time, and you can listen to the rest of the story.")
sm.completeQuest(parentID)
sm.dispose()
