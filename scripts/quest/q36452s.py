# 36452 The Empress's Spear and Shield - Kimu, A Path Out of the Forgotten Forest
BOX_CLOSEABLE = 36
KIMU = 1541140

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KIMU)
sm.sendNext("#face0#Oh, but don't let me keep you.")
sm.sendSay("#face0#Please take the portal behind me to the waiting area.")
sm.startQuest(parentID)
sm.dispose()
