# 58768 [Mushroom Shrine Tales] Fury of the Nine-Tailed Fox - start
NUE = 9112043
PARAM_4 = 4
NUE_9111004 = 9111004
THE_NINE_TAILED_FOX = 800023019

sm.setSpeakerType(4)
sm.setSpeakerID(NUE)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(NUE_9111004)
if not sm.sendAskYesNo("Are you ready?\r\n(A boss battle will begin if you accept.)"):
    sm.dispose()
sm.warp(THE_NINE_TAILED_FOX)
sm.dispose()
