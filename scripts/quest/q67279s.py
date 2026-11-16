# 67279 [Sia Astelle] Making a Meteor-ier Shower - start
STORY_LINE = 37
TWINKLING_VALLEY_3 = 867172002
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.playExclSoundWithDownBGM("GL_Sia.img/SiaVoice/5/8", 100)
sm.sendNext("#face0#Though with Cosmic Starlight, I could make an especially brilliant shower.")
sm.sendSay("#face0#If you have time, go collect some #bCosmic Starlight#k. I'll get ready to make a meteor shower in the meanwhile.")
sm.startQuest(parentID)
sm.warp(TWINKLING_VALLEY_3)
sm.dispose()
