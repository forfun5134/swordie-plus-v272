# 36459 The Heart of a Knight - Kiku, Knights Test Site 2: hands you on to the last instructor in the garden (the quest completes at the end of that scene)
NEXT_MAP = 993166407
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Now all that's left is the final test. For that, I'll hand you off to someone else.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face2#Someone else?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendSay("#face0#Yes, if you follow this road, you'll see a little garden. Your last instructor's waiting for you there.")
sm.sendSay("#face0#Good luck.")
sm.warp(NEXT_MAP)
sm.dispose()
