# 67281 [Sia Astelle] Uproarious Sound - end
SIA_LINE_CLOSEABLE = 44
STAR_GARDEN_867172026 = 867172026
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/6/0", 100)
sm.sendNext("#face0#That's them taken care of. For now.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/6/1", 100)
sm.sendSay("#face0#How odd... I don't think they were trying to steal wishes, like Algol said.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/6/2", 100)
sm.sendSay("#face6#Hmm? Algol?")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/6/3", 100)
sm.sendSay("#face3#Where did you hide? Algol? Algol!")
sm.sendSay("#face0#I better go to the Star Garden to find Algol.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.addLevel(1)
sm.warp(STAR_GARDEN_867172026)
sm.dispose()
