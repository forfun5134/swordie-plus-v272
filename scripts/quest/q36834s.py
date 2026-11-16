# 36834 [Ren] Anywhere But Here - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face0##fc0xFFbfbfbf#(The High Flora won't be getting up soon... But the longer I stay here, the more likely they are to catch up to me.)")
sm.sendSay("#face0##fc0xFFbfbfbf#(Saya... You asked me to leave. So I will. But...where should I go?)")
sm.sendSay("#face0##fc0xFFbfbfbf#(I could feel the power Saya gave flowing into each of my Plum Blossom techniques. There isn't a place in this world out of my reach.)")
sm.sendSay("#face0##fc0xFFbfbfbf#(I only need to choose a destination.) ")
if sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(Maybe I should ask Karman. And I should say goodbye, in any case.)"):
    sm.startQuest(parentID)
sm.dispose()
