# 67284 [Sia Astelle] Antares Lost - end
STORY_LINE_CLOSEABLE = 36
SEA_OF_DARKENED_STARS_3_867172052 = 867172052
SIRIUS = 9402216

sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#We've taken care of some, but this place is still full of dark energy. We must find Antares before they return.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.warp(SEA_OF_DARKENED_STARS_3_867172052)
sm.dispose()
