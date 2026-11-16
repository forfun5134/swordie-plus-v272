# 1461 5th Job: Blessings of the Goddess, end
MEMORY_KEEPER = 2140001

sm.setSpeakerType(3)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(MEMORY_KEEPER)
sm.sendNext("So, you have met with the goddesses and earned their trust. I knew you would succeed.")
sm.completeQuest(parentID)
sm.dispose()
