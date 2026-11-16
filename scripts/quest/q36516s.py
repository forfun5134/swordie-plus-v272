# 36516 Cygnus Knights Neinheart call: the line GMS shows before the quest stays unavailable
BOX_CLOSEABLE = 36
NEINHEART = 1541133

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#Hello, #h0#. How goes your training?")
sm.dispose()
