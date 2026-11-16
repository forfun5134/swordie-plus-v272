# 36454 Empress's Gift - end (Kinu): handed in wearing the hat
BOX_CLOSEABLE = 36
KINU = 1541143

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KINU)
sm.sendNext("#face0#Good! You look knightly.")
sm.sendSay("#face0#I hope you feel that way too. But this is just the beginning.")
sm.sendSay("#face0#Talk to me again, and we'll start the Trial.")
sm.completeQuest(parentID)
sm.dispose()
