# 36451 Knight's Path - Kimu, A Path Out of the Forgotten Forest
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
PLAYER = 1541178
KIMU = 1541140

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIMU)
sm.sendNext("#face0#You're here for the Trials, yes? Heh, or are you just out for a stroll?")
sm.sendSay("#face0#I'm Kimu. I help run the Trials.")
sm.sendSay("#face0#They're about to begin, and we have a lot of applicants this time around.")
sm.sendSay("#face0#What's your name?")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#My name's #h0#.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KIMU)
sm.sendSay("#face0##h0#... That's a knightly name.")
sm.sendSay("#face0#Are you ready?")
sm.completeQuestNoCheck(parentID)
sm.dispose()
