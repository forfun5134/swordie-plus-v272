# 36827 [Ren] Trip Into the Ship - start
REN = 3006670
VALLORA_410004100 = 410004100

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(First things first... I better board the ship.)"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(VALLORA_410004100)
sm.dispose()
