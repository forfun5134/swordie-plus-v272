# 67299 [Sia Astelle] John and the Horned Conch - end
SIA_LINE_CLOSEABLE = 44
STORY_LINE_CLOSEABLE = 36
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#How do you find something valuable here?")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#The temple priests might know. Sia, let's ask them.")
sm.completeQuest(parentID)
sm.dispose()
