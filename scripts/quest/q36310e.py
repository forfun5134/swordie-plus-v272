# 36310 About the Master of Disguise - end (Athena Pierce): she takes Neinheart's Letter
NEINHEART_LETTER = 4033888
BOX_CLOSEABLE = 36
SELF_CLOSEABLE = 548
ATHENA = 1541027
PLAYER = 1541034 if chr.getAvatarData().getAvatarLook().getGender() == 1 else 1541033

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.sendNext("#face0##h0#, I heard you helped catch Olive. Very nice work.")
sm.setParam(SELF_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(PLAYER)
sm.sendSay("#face0#Lady Athena, please take a look at this letter.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(ATHENA)
sm.sendSay("#face0#A letter from the Empress's tactician...")
sm.sendSay("#face0#Give me some time with this, if you would. ")
sm.completeQuest(parentID)
sm.consumeItem(NEINHEART_LETTER, 1)
sm.dispose()
