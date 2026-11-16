# 67296 [Sia Astelle] Fallen Stars - end
STORY_LINE_CLOSEABLE = 36
SHINING_FOREST_PATH_867172038 = 867172038
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendNext("#face0#Alchiba's lost her light...")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.warp(SHINING_FOREST_PATH_867172038)
sm.dispose()
