# 67291 [Sia Astelle] Oort Surrounded by Darkness - end
SIA_LINE_CLOSEABLE = 44
STORY_LINE_CLOSEABLE = 36
SEA_OF_DARKENED_STARS_1_867172028 = 867172028
SIA_ASTELLE = 9402210
SIRIUS = 9402216

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face0#There's so much darkness... Argh. No matter how much I purify, her shadow won't vanish.")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#Sia... it's too late. The darkness has consumed Bellatrix completely.")
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face8#No... Bellatrix...")
sm.sendSay("#face0#The darkness that consumed Bellatrix... I think that vortex is the source.")
sm.sendSay("#face0#Look up at the sky, Sirius.")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIRIUS)
sm.sendSay("#face0#Let's hurry before it's too late, Sia.")
sm.completeQuest(parentID)
sm.addLevel(1)
sm.warp(SEA_OF_DARKENED_STARS_1_867172028)
sm.dispose()
