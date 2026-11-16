# 36824 [Ren] Bunny Steps - end
KARMAN = 3006674

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KARMAN)
sm.sendNext("#face2#Find the necklace? Good. And I'm glad to see you're still on your feet.")
sm.sendSay("#face3#That's worth ten tokens--I'll mark them down on the ledger.")
sm.completeQuest(parentID)
sm.addLevel(3)
sm.dispose()
