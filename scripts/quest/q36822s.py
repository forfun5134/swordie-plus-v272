# 36822 [Ren] Preparing for Winter - start
REN = 3006670

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
if not sm.sendAskYesNo("#face0##fc0xFFbfbfbf#(There may still be herbs #b#m410004104##fc0xFFbfbfbf#, if I look.)"):
    sm.dispose()
sm.sendNext("#face0##fc0xFFbfbfbf#(I should take some potions, just in case.)\r\n\r\n#r* Press the default hotkey (I) to move your potions to a quick slot.\r\nYou can buy more potions from the merchant in town.")
sm.startQuest(parentID)
sm.sendSay("#face0##fc0xFFbfbfbf#(Saya's right... In this state, even gathering herbs might be too much for me. I'll have to use my skills carefully.)\r\n\r\n#r* Use the default key binding (K) to open the skill window and distribute skill points (SP).\r\nBe sure to assign any frequently used skills to your skill bar.")
sm.dispose()
