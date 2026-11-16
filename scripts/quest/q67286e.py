# 67286 [Sia Astelle] Dark Current - end
SIA_LINE_CLOSEABLE = 44
OORT_CLOUD_867172054 = 867172054
SIA_ASTELLE = 9402210

sm.setParam(SIA_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/7/2", 100)
sm.sendNext("#face2#I've never seem them behave so violently.\r\nSomething must have set them off...")
sm.sendSay("#face2#Let's return to Oort and figure out what could have riled them up.")
sm.warp(OORT_CLOUD_867172054)
sm.dispose()
