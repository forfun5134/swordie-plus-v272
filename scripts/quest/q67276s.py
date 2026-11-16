# 67276 [Sia Astelle] Cosmic Silence - start
SIA_LINE_CLOSEABLE = 44
OORT = 867172003
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#The Zeta should have the Cosmic Silence.")
sm.startQuest(parentID)
sm.warp(OORT)
sm.dispose()
