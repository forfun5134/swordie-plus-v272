# (Lv60) Advanced Knight (20767): Cygnus's send-off after the knighting
BOX_CLOSEABLE = 36
CYGNUS = 1541130

sm.completeQuestNoRewards(parentID)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(CYGNUS)
sm.sendSay("#face0#From this moment forth, you stand ready to face your greatest challenges.")
sm.sendSay("#face0#And I know that you will overcome them. May your honor and faith shine brightly.")
sm.dispose()
