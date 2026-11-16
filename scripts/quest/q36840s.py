# 36840 [Ren] Pressed Plum Blossoms - start
REN = 3006670
HANDSOME_MONKS_TEMPLE_410000230 = 410000230

sm.setSpeakerType(3)
sm.setParam(36)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(REN)
sm.sendNext("#face7##fc0xFFbfbfbf#(I'm not as strong as I was when Saya and I traveled together...but I'm not too far off, either.)")
sm.sendSay("#face7##fc0xFFbfbfbf#(I feel like I can use the stronger Plum Blossom techniques again, thanks to Saya's power.)")
sm.sendSay("#face10##fc0xFFbfbfbf#(...)")
sm.sendSay("#face7##fc0xFFbfbfbf#(No use. It's been too long since I last used them. I need to practice from the start again, or I'll only get someone hurt.)")
if not sm.sendAskYesNo("#face7##fc0xFFbfbfbf#(Hmm... I wonder if the Plum Blossom manual is still where I hid it...)\r\n\r\n#b(* If you accept you'll be moved to find the hidden manual.)"):
    sm.dispose()
sm.setReturnField()
sm.startQuestNoCheck(parentID)
sm.warp(HANDSOME_MONKS_TEMPLE_410000230)
sm.dispose()
