# 36829 [Ren] An Eerie Inquiry - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(This could be my chance to heal Saya... I should ask Karman for more details.)"):
    sm.dispose()
sm.dispose()
