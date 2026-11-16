# Grieving Grotto : Grieving Grotto: Audience Chamber (800022520)
THE_SPECTRAL_TRIAL = 58752
NUE = 9112020
PARAM_4 = 4
NUE_9111013 = 9111013
AUDIENCE_CHAMBER = 800022500

sm.lockInGameUI(False, True)
sm.setQuestEx(THE_SPECTRAL_TRIAL, "aKey", "2")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "bKey", "2")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "count", "0")
sm.setSpeakerType(4)
sm.setSpeakerID(NUE)
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(NUE_9111013)
if not sm.sendAskYesNo("It's over for the both of you!\r\n(The trial will begin when you accept.)"):
    sm.dispose()
sm.warp(AUDIENCE_CHAMBER)
sm.dispose()
