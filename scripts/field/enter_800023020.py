# Kurama's Mind : Berserk Nine-Tailed Fox (800023020)
FURY_OF_THE_NINE_TAILED_FOX = 58768
KURAMA_NPC = 9112058
BOX_FLIP = 57
GUARDIAN_S_CAVE = 800023018

if sm.hasQuestCompleted(FURY_OF_THE_NINE_TAILED_FOX):
    sm.warp(GUARDIAN_S_CAVE)
    sm.dispose()
sm.spawnNpcIfAbsent(KURAMA_NPC, 520, 92)
sm.setQuestEx(FURY_OF_THE_NINE_TAILED_FOX, "phase", "2")
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendSayOkay("Kurama!")
sm.dispose()
