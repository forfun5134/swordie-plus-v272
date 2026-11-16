# 36830 [Ren] To Saya's Side - start
REN = 3006670
NEAR_THE_LAKE_993267325 = 993267325

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face2##fc0xFFbfbfbf#(The imugi of Vallora... It has to be Saya. Why would someone come looking for her?)")
if not sm.sendAskYesNo("#face2##fc0xFFbfbfbf#(What if they've found her already...? I need to get home--now!)\r\n\r\n#b(* If you accept, you'll go to the Serpent's Heartwaters.)"):
    sm.dispose()
sm.warp(NEAR_THE_LAKE_993267325)
sm.dispose()
