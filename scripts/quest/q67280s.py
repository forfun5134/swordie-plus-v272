# 67280 [Sia Astelle] Darkened Wishes - start
SIA_LINE_CLOSEABLE = 44
STORY_LINE_CLOSEABLE = 36
STAR_FOREST_2 = 867172009
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/7/5", 100)
sm.sendNext("#face0#Creatures here are always sensitive to the state of peoples' wishes. I should investigate.")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/7/6", 100)
sm.sendSay("#face0#Sia, let's collect more wishes first, just in case.")
sm.sendSay("#face0#It's possible that the #bFlings#k are stealing #bmortal wishes#k. Let's investigate.")
sm.startQuest(parentID)
sm.warp(STAR_FOREST_2)
sm.dispose()
