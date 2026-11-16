# 36833 [Ren] Saya - start
REN = 3006670
SOMEWHERE_IN_VALLORA_993267328 = 993267328

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(I should get back to Saya.)\r\n\r\n#b(* If you accept, you'll return to Saya with the elixir.)"):
    sm.dispose()
sm.warp(SOMEWHERE_IN_VALLORA_993267328)
sm.dispose()
