# 67299 [Sia Astelle] John and the Horned Conch - start
SIA_LINE_CLOSEABLE = 44
STORY_LINE_CLOSEABLE = 36
LITH_HARBOR_867172066 = 867172066
OLAF = 1002101
SIA_ASTELLE = 9402210

sm.setSpeakerType(3)
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendNext("#face6#Is this a... harbor?")
sm.sendSay("#face0#Could the other constellations be here...? Oh? It's rather noisy all of a sudden.")
sm.sendSay("#face0#That person there might know what's going on.")
sm.setParam(STORY_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(OLAF)
sm.sendSay("#face0#It was wondrous! Simply wondrous! I saw #bJohn#k catch something amazing!")
sm.setParam(SIA_LINE_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SIA_ASTELLE)
sm.sendSay("#face0#Perhaps I should meet this John for myself.")
sm.warp(LITH_HARBOR_867172066)
sm.dispose()
