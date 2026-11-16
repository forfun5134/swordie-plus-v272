# 67278 [Sia Astelle] Making Meteor Showers - end
STORY_LINE_CLOSEABLE = 36
OORT_CLOUD_867172004 = 867172004
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/5/6", 100)
sm.sendNext("#face0#That was quick, Sia.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/5/7", 100)
sm.sendSay("#face0#When people see shooting stars, they offer up their dearest wishes...")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.addLevel(1)
sm.warp(OORT_CLOUD_867172004)
sm.dispose()
