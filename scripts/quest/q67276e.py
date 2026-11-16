# 67276 [Sia Astelle] Cosmic Silence - end
SIA_LINE_CLOSEABLE = 44
OORT_CLOUD_867172025 = 867172025
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#All right. Let's go back.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.warp(OORT_CLOUD_867172025)
sm.dispose()
