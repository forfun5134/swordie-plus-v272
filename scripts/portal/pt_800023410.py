# Bandits! - Fox Canyon -> Fox Mountain : Guardian's Cave
CLIMBING_FOX_MOUNTAIN = 58758
IZUNA = 9111007
BOX = 37
GUARDIAN_S_CAVE = 800023006

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendNext("#face1#Everybody, this way!")
sm.completeQuestNoCheck(CLIMBING_FOX_MOUNTAIN)
sm.warpInstanceOut(GUARDIAN_S_CAVE, 0)
sm.dispose()
