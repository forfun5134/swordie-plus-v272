# 36844 [Ren] With Open Eyes - start (4th job)
REN = 3006670
MU_LUNG_DOJO_ENTRANCE = 925020000

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face7##fc0xFFbfbfbf#(I'm back to my old strength again, like when Saya and I were traveling across Grandis.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(But...there's still power in Saya's Imugi Gem that I haven't been able to access.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(I don't think I can reach it with the techniques I already know... And I've already mastered everything the Plum Blossom manual had to teach me.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(I need a way to challenge myself. It's like Saya said... To soar, I need to find strength in this world, not apart from it.)")
if not sm.sendAskYesNo("#face7##fc0xFFbfbfbf#(Isn't there a famous dojo in Maple World? Perhaps they can help me.)\r\n\r\n#b(* If you accept, you'll be moved to Mu Lung Dojo.)"):
    sm.dispose()
sm.setReturnField()
sm.startQuestNoCheck(parentID)
sm.setQRValue(parentID, "rMap=" + str(sm.getFieldID()))
sm.warp(MU_LUNG_DOJO_ENTRANCE)
sm.sendNext("#face7##fc0xFFbfbfbf#(So this is a Maple World dojo...)")
sm.sendSay("#face7##fc0xFFbfbfbf#(Maybe I should go to a higher place.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(There seems to be a back alley over there.)")
sm.setQRValue(parentID, sm.getQRValue(parentID) + ";say=1")
sm.dispose()
