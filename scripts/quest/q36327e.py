# 36327 The Truth Beneath the Hat - Cartalion, Pantheon
BOX = 37
CARTALION = 1541072
EXP_REWARD = 22462

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CARTALION)
sm.playExclSoundWithDownBGM("Voice6.img/adventure/2/9_0", 100)
sm.sendNext("#face0#You need something?")
if sm.completeQuest(parentID):
    sm.giveExp(EXP_REWARD)
sm.dispose()
