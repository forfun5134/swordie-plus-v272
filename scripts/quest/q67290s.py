# 67290 [Sia Astelle] In Search of Antares - start
SIA_LINE = 45
STAR_GARDEN_867172056 = 867172056
SIA_ASTELLE = 9402210

sm.setParam(SIA_LINE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/2/2", 100)
sm.sendNext("#face3#I have to hurry, before Antares is missed.")
sm.warp(STAR_GARDEN_867172056)
sm.dispose()
