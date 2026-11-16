# 36838 [Ren] The Master Archer - start
FAROL = 3006665

sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(FAROL)
if not sm.sendAskYesNo("#face0#Ready? Then let's go!"):
    sm.dispose()
sm.startQuest(parentID)
sm.dispose()
