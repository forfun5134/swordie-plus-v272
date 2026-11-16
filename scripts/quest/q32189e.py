# 32189 [Riena Strait] Saving the Glacier 2 - end
GLACIER_CUTTER_CUTSCENE = 141050400
NORA = 1510007

sm.setSpeakerID(NORA)
sm.setParam(1)
sm.sendNext("What'cha got there?")
sm.sendSay("#i4030030##b#t4030030##k\r\n\r\nThat's a Glacier Core Fragment... That will freeze anything! Somebody must have big plans if they have this many.")
sm.setParam(3)
sm.sendSay("#bThis looks pretty suspicious. What are they after?")
sm.warp(GLACIER_CUTTER_CUTSCENE)
sm.dispose()
