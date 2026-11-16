# 36828 [Ren] Hold It Close - start
REN = 3006670
SOMEWHERE_INSIDE_THE_SHIP_993267323 = 993267323

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(That guard must know where the hold is...)\r\n\r\n#b(* If you accept, you'll go to the Suspicious Entrance.)"):
    sm.dispose()
sm.warp(SOMEWHERE_INSIDE_THE_SHIP_993267323)
sm.dispose()
