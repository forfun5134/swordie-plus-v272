# 36458 Combat Technique - end (Kiku)
FEATHER = 4036882
FEATHER_COUNT = 3
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Not bad. You're almost on par with the knights in training.")
sm.consumeItem(FEATHER, FEATHER_COUNT)
sm.completeQuest(parentID)
sm.dispose()
