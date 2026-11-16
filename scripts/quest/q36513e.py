# 36513 [Cygnus Knights] Wiz the Librarian (Neinheart, end)
BOX_CLOSEABLE = 36
NEINHEART = 1541133

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(NEINHEART)
sm.sendNext("#face0##h0#, it's good to see you well.")
sm.completeQuest(parentID)
sm.giveExp(554060)
sm.dispose()
