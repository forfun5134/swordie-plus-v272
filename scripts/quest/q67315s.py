# 67315 [Sia Astelle] A Voyager Revealed - start
SIA_LINE_CLOSEABLE = 44
REFUGE_OF_THE_LOST_STAR_867172042 = 867172042
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#I've finally returned to Oort.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/13/0", 100)
sm.sendSay("#face0#Now everything is back in its proper place.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/13/1", 100)
sm.sendSay("#face1#Izar will return soon. I...I believe in Isaac.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/13/2", 100)
sm.sendSay("#face0#Isaac will do he can to find Izar. He won't let me down.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/13/3", 100)
sm.sendSay("#face3#But my work isn't done. I need to go to the valley...it's the origin of the darkness.")
sm.warp(REFUGE_OF_THE_LOST_STAR_867172042)
sm.dispose()
