# Kurama (9112058), Kurama's Mind : Berserk Nine-Tailed Fox
KURAMA = 9112058
KURAMA_FACE = 9111015
PARAM_4 = 4
KURAMA_S_FEAR_MAP = 800023300

sm.setSpeakerType(4)
sm.setSpeakerID(KURAMA)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(KURAMA_FACE)
if sm.sendAskYesNo("Let me show you the power of the Nine-Tailed Fox!\r\n(A boss battle will begin if you accept.)"):
    sm.warpInstanceIn(KURAMA_S_FEAR_MAP, 0)
sm.dispose()
