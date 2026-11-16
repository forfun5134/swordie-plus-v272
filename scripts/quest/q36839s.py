# 36839 [Ren] A Wanderer Once More - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face7##fc0xFFbfbfbf#(Hmm. Athena Pierce at the Bowman Instructional School in Henesys... Which way?)"):
    sm.dispose()
sm.startQuest(parentID)
sm.dispose()
