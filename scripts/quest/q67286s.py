# 67286 [Sia Astelle] Dark Current - start
STORY_LINE_CLOSEABLE = 36
STAR_FOREST_1 = 867172008
VOYAGER = 9402240

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(VOYAGER)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/7/0", 100)
sm.sendNext("#face0#Now that I've seen the newborn stars, I should return to the world.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/7/1", 100)
sm.sendSay("#face0#Incidentally, there seems to be a commotion beyond the garden, Sia Astelle.\r\nSomething may need your attention.")
sm.sendSay("#face0#Doesn't that sound like the Bagh? You should check it out.")
sm.startQuest(parentID)
sm.warp(STAR_FOREST_1)
sm.dispose()
