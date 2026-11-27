# 36330 Signs of Suspicion - Kyrin in the Navigation Room
BOX_CLOSEABLE = 36
KYRIN = 1541032
EXP_REWARD = 236072

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KYRIN)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/30/2", 100)
sm.sendNext("#face0#Welcome to the Nautilus. Are you here to become a Pirate?")
if sm.completeQuest(parentID):
    sm.giveExp(EXP_REWARD)
sm.dispose()
