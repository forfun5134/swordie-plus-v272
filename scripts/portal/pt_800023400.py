# Bandits! - Fox Hill -> Bandits! - Fox Canyon
CLIMBING_FOX_MOUNTAIN = 58758
IZUNA = 9111007
BOX = 37
FOX_CANYON = 800023410

sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(IZUNA)
sm.sendNext("#face1#This way!")
sm.setQuestEx(CLIMBING_FOX_MOUNTAIN, "stage0", "2")
sm.setQuestEx(CLIMBING_FOX_MOUNTAIN, "stage1", "2")
sm.warpInstanceIn(FOX_CANYON, 0)
sm.dispose()
