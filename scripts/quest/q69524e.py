# 69524 [Quanah] The Battlesim
BOX = 37
ALTHEA = 9201880
ALTHEA_9201912 = 9201912
BOX_CLOSEABLE = 36
BATTLESIM_ENTRANCE = 693100020
INSPECTOR_LEVEL = 506503
REQUIRED_INSPECTOR_LEVEL = 5

level = sm.getQuestEx(INSPECTOR_LEVEL, "level")
if not level or int(level) < REQUIRED_INSPECTOR_LEVEL:
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_5_1.mp3", 100)
sm.sendNext("#face0#How's your training coming along?")
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_5_2.mp3", 100)
sm.sendSay("#face0#Seems like you've got the basics down. Good.")
sm.setSpeakerType(4)
sm.setSpeakerID(ALTHEA_9201912)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.playExclSoundWithDownBGM("GL_Quanah.img/v272_Voice/Quanah_5_3.mp3", 100)
if not sm.sendAskYesNo("#face0#Come with me. We're going to the Battlesim.\r\n\r\n#b(If you accept, you'll travel to Battlesim Entrance.)"):
    sm.dispose()
sm.warp(BATTLESIM_ENTRANCE)
sm.dispose()
