# Nue (9112020), Grieving Grotto: the Spectral Trial of Mushroom Shrine Tales begins in the Audience Chamber
THE_SPECTRAL_TRIAL = 58752
NUE = 9111013
AUDIENCE_CHAMBER = 800022500

sm.setQuestEx(THE_SPECTRAL_TRIAL, "aKey", "2")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "bKey", "2")
sm.setQuestEx(THE_SPECTRAL_TRIAL, "count", "0")
sm.setSpeakerType(4)
sm.setParam(4)
sm.setInnerOverrideSpeakerTemplateID(NUE)
if not sm.sendAskYesNo("It's over for the both of you!\r\n(The trial will begin when you accept.)"):
    sm.dispose()
sm.warp(AUDIENCE_CHAMBER)
sm.dispose()
