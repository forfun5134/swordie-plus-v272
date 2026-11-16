# 36308 Stolen Treasure - end (Athena Pierce, Bowman Instructional School)
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
ATHENA = 1541027
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.completeQuest(parentID)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/5", 100)
sm.sendNext("#face0#Welcome to the Bowman Instructional School.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Hi, I'm #h0#.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/6/6", 100)
sm.sendSay("#face0#What brings you here?")
sm.dispose()
