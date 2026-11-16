# [Hyper Blink] (Lv. 30) The Hunt is On!
SPIEGELMANN = 9063175
BOX = 37
BOX_CLOSEABLE = 36
BOX_FLIP = 57
BOX_FLIP_CLOSEABLE = 56

sm.setSpeakerType(3)
sm.setColor(1)
if not chr.getLevel() >= 30:
    sm.dispose()
sm.completeQuestNoCheck(parentID)
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(SPIEGELMANN)
sm.sendNext("#face0#You've already reached level 30! Let's move on to the next step!")
sm.dispose()
