# 3006666(Farol)
FAROL = 3006666

sm.setSpeakerType(3)
sm.setParam(4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(FAROL)
if not sm.sendAskYesNo("Huh? You got business in Vallora? Want a lift to the Remote Island?"):
    sm.dispose()
sm.dispose()
