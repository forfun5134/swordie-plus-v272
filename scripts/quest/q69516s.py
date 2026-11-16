# 69516 [Quanah] The Inspectors' Suggestion
BOX = 37
INSPECTOR_GENERAL = 9201882
INSPECTOR_GENERAL_9201916 = 9201916
BOX_CLOSEABLE = 36
INSPECTOR_GENERAL_S_OFFICE = 693100019

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(INSPECTOR_GENERAL)
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_3_1.mp3", 100)
sm.sendNext("#face0#Are you ready to proceed?")
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_3_2.mp3", 100)
sm.sendSay("#face0#I imagine this is all quite a shock, but you've comported yourself well. I expected nothing else.")
sm.setSpeakerType(4)
sm.setSpeakerID(INSPECTOR_GENERAL_9201916)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(INSPECTOR_GENERAL)
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_3_3.mp3", 100)
if not sm.sendAskYesNo("#face0#I believe we owe you an explanation.\r\n\r\n#b(Accept to hear the Inspector General's explanation.)"):
    sm.dispose()
sm.warp(INSPECTOR_GENERAL_S_OFFICE)
sm.dispose()
