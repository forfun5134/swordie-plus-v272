# 32649 [Grand Athenaeum] Nameless Mercenary - start
PARAM_5 = 5
MAPLE_ADMINISTRATOR = 9010000
BIRTH_OF_THE_BLACK_MAGE = 302090500

sm.setSpeakerType(3)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(MAPLE_ADMINISTRATOR)
if sm.sendAskYesNo("Would you like to skip the tutorial cutscenes?"):
    sm.warp(BIRTH_OF_THE_BLACK_MAGE)
sm.dispose()
