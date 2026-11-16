# 67282 [Sia Astelle] Finding Something Rare - start
STORY_LINE_CLOSEABLE = 36
SIA_LINE_CLOSEABLE = 44
NORTH_PANTHEON_PLAINS = 400040100
KYLAN = 3000003
SIA_ASTELLE = 9402210

sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KYLAN)
sm.sendNext("#face0#Ah, hello. It is always a pleasure to welcome a new visitor. Please call me Monk Kylan.")
sm.sendSay("#face0#Something... rare? I suppose the rarest thing here would be the #bLaloong Horn#k found in North Pantheon Plains.")
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face0#Thank you. Let's go, Siri.")
sm.startQuest(parentID)
sm.warp(NORTH_PANTHEON_PLAINS)
sm.dispose()
