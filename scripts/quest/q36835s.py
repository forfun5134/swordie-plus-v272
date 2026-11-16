# 36835 [Ren] Wanted - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face0##fc0xFFbfbfbf#(I forgot that I could hide my ears... It's been so long since I've felt a need to.)")
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(There was a trick I used to hide my ears...)"):
    sm.dispose()
sm.completeQuestNoRewards(parentID)
sm.sendNext("#face7##fc0xFFbfbfbf#(Hm... Like this?)\r\n\r\n#r(* You can use the Shapeshift skill to hide or show your ears.)")
sm.dispose()
