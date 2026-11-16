# 36463 Who Is Baroq? Part 2 - end (picking up Ereve's Lost Treasure completes it on its own)
NEXT_MAP = 130000000
SELF_CLOSEABLE = 548
PLAYER = 1541178

sm.setSpeakerType(3)
sm.setParam(SELF_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendNext("#face0#(I've found the treasure. But something's off...)")
sm.sendSay("#face0#(I would have thought a boss of the Black Wings would be stronger.)")
sm.sendSay("#face0#(Well, let's see what Neinheart has to say.)")
sm.completeQuest(parentID)
sm.warp(NEXT_MAP)
sm.dispose()
