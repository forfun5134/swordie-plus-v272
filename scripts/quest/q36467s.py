# 36467 The 5 Paths of the Knights - Neinheart (Ereve): pick a unit; the Chief Knights explain the five paths
BOX_CLOSEABLE = 36
NEINHEART = 1541133

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0#Congratulations, Sir Knight. And if you're wondering, yes, the 'Sir' is gender-neutral here.")
sm.sendSay("#face0#But this is just the beginning. As a knight-in-training, your first task is to choose which unit to join.")
sm.sendSay("#face0#The Chief Knights, off to my left, can explain each one to you.")
sm.sendSay("#face0#Speak with them, then choose the unit that best suits you.")
sm.sendSay("#face0#Once you've done so, I will give you your first official mission.")
sm.completeQuestNoCheck(parentID)
sm.dispose()
