# 36453 Start the Entry Test - end (Kiku at the far end of the Physical Training Yard); the next test is on Knights Test Site 1
NEXT_MAP = 993166405
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#All right. You meet the baseline. Looks like we have some decent candidates today.")
sm.sendSay("#face0#What's your name?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#My name is #h0#.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendSay("#face0#Well, #h0#, the real Trials start now, so don't get careless.")
sm.completeQuest(parentID)
sm.warp(NEXT_MAP)
sm.dispose()
