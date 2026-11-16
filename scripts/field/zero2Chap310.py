# Henesys : Front of Larelle's House (323090310)
BOX_FLIP = 41
LARELLE_S_HOUSE = 323090320

if not sm.hasQuest(40924):
    sm.dispose()
sm.lockInGameUI(True, True)
sm.sendDelay(500)
sm.setSpeakerType(3)
sm.setInnerOverrideSpeakerTemplateID(2400005)
sm.setParam(BOX_FLIP)
sm.sendNext("#face10#Ugh, what a pain. How was I supposed to know she was all prison-soft?")
sm.sendSay("#face10#She could've just said something... I'm not heartless.")
sm.sendSay("#face10#...Such a dummy.")
sm.sendDelay(500)
sm.lockInGameUI(False, True)
sm.warp(LARELLE_S_HOUSE)
sm.dispose()
