# 69523 [Quanah] Emergency Escape
BOX_FLIP = 57
BOX = 37
ALTHEA = 9201880
ALTHEA_9201911 = 9201911
BOX_CLOSEABLE = 36
EMERGENCY_ESCAPE = 693100034

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("I have a question. What happens to you if you're badly hurt during training?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face0#Ah, not to worry. If you're knocked out, the system will move you right to a safe place.")
sm.setParam(BOX_FLIP)
sm.sendSay("If that happens, do you lose anything you've gained in training, like your equipment or your Dimensional skills?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
sm.sendSay("#face1#Ah, maybe I should just show you. Get ready.")
sm.setParam(BOX_FLIP)
sm.sendSay("Wait, what?!")
sm.setSpeakerType(4)
sm.setSpeakerID(ALTHEA_9201911)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ALTHEA)
if not sm.sendAskYesNo("#face1#One, two, three!\r\n\r\n#b(* If you accept, you'll travel to the Emergency Escape.)"):
    sm.dispose()
sm.warp(EMERGENCY_ESCAPE)
sm.dispose()
