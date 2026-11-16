# 141050200 - Riena Strait boss
NORA = 1510007
GLACIER_CUTTER = 141050300

sm.setSpeakerType(3)
sm.setParam(5)
sm.setInnerOverrideSpeakerTemplateID(NORA)
if sm.sendAskYesNo("Let's go to the #bGlacier Cutter#k.") and sm.checkParty():
    sm.warpInstanceIn(GLACIER_CUTTER, 0, True)
sm.dispose()
