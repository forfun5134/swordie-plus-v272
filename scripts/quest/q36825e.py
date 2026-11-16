# 36825 [Ren] Cripes Those Snipes - end
KARMAN = 3006674

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KARMAN)
sm.sendNext("#face0#You drove off the Snipes already? Good. Looks like you haven't lost your edge after all.")
sm.sendSay("#face3#That's another ten tokens, which means you have twenty so far. I've written it all down.")
sm.sendSay("#face0#And...I think you can handle a higher paying job now.")
sm.completeQuest(parentID)
sm.addLevel(3)
sm.dispose()
