# 36302 Sugar the Mighty - end (Sugar, Snail Park)
BOX_CLOSEABLE = 36
SUGAR = 1541022

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SUGAR)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/36/2", 100)
sm.sendNext("#face2#Hehe, good, you're here.")
sm.completeQuest(parentID)
sm.dispose()
