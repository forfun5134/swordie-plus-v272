# 67279 [Sia Astelle] Making a Meteor-ier Shower - end
STORY_LINE_CLOSEABLE = 36
OORT_CLOUD_867172036 = 867172036
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/5/9", 100)
sm.sendNext("#face0#I knew you'd return quickly, Sia!\r\nNow I'll be able to fill the sky with light.")
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/5/10", 100)
sm.sendSay("#face0#Sia, head to Oort when you're ready. I'll go ahead and prepare.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.addLevel(1)
sm.warp(OORT_CLOUD_867172036)
sm.dispose()
