# 36456 Physical Training - end (Kiku)
BOX_CLOSEABLE = 36
KIKU = 1541142

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIKU)
sm.sendNext("#face0#Hmm, not bad. We'll have to keep an eye on you.")
sm.sendSay("#face0#If you pass the rest of the Trials, that is.")
sm.sendSay("#face0#All right, that's another test out of the way. Nice work.")
sm.sendSay("#face0#Now that you've had a chance to move around, take a break. You'll want to be in top condition for this next test.")
sm.completeQuest(parentID)
sm.dispose()
