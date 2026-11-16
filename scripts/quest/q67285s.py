# 67285 [Sia Astelle] Friend of the Constellations - start
STORY_LINE = 37
SIA_LINE = 45
OORT_CLOUD_867172030 = 867172030
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setParam(STORY_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#Very good. Then we should--hm? What was that sound?")
sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face6#I don't know, but it came from outside... Let's investigate.")
sm.warp(OORT_CLOUD_867172030)
sm.dispose()
