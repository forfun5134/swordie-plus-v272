# Kurama's Mind : The Nine-Tailed Fox (800023019)
FURY_OF_THE_NINE_TAILED_FOX = 58768
KURAMA_NPC = 9112058
BOX = 37
KURAMA = 9111015
BERSERK_NINE_TAILED_FOX = 800023020
GUARDIAN_S_CAVE = 800023018

if sm.hasQuestCompleted(FURY_OF_THE_NINE_TAILED_FOX):
    sm.warp(GUARDIAN_S_CAVE)
    sm.dispose()
sm.lockInGameUI(True, False)
sm.spawnNpcIfAbsent(KURAMA_NPC, 520, 92)
sm.setQuestEx(FURY_OF_THE_NINE_TAILED_FOX, "phase", "1")
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KURAMA)
sm.sendNext("#face0#Ha. Hahah. Uahahaha!")
sm.sendSay("#face0#You must have guts to come here!")
sm.sendSay("#face0#Let me show you the power of the Nine-Tailed Fox!")
sm.sendDelay(1000)
sm.showFieldEffect("Effect2.img/JPzipang/kuraBoss", 0)
sm.sendDelay(3000)
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(BERSERK_NINE_TAILED_FOX)
sm.dispose()
