# 67283 [Sia Astelle] The Dark Vortex - end
STORY_LINE_CLOSEABLE = 36
SEA_OF_DARKENED_STARS_2_867172047 = 867172047
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#I think it calmed down a bit now. Let's hurry to the vortex.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.warp(SEA_OF_DARKENED_STARS_2_867172047)
sm.dispose()
