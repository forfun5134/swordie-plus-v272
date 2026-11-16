# 68559 [Sengoku Warriors] The Black Heart of Edelstein - start
BOX_CLOSEABLE = 36
MOURI_MOTONARI = 9401182
KANNA = 9131015
MOURI_MOTONARI_9130008 = 9130008
EDELSTEIN_TEMPORARY_AIRPORT = 874010030

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(MOURI_MOTONARI)
sm.sendNext("#face0#We captured an #rOda Ninja#k near Honnou-ji.")
sm.sendSay("#face0#After some...interrogation, they revealed the whereabouts of the Oda army's liaison to the #rBlack Wings#k.")
sm.sendSay("#face3#They meet at #bVerne Mine#k in #bEdelstein#k.")
sm.sendSay("#face3#I sent #bYukimori#k ahead. Meet with him at the #bEdelstein Temporary Airport#k and look into the situation.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendSay("#face0#Edelstein...")
sm.setSpeakerType(4)
sm.setSpeakerID(MOURI_MOTONARI_9130008)
if not sm.sendAskYesNo("#face0#Should I head out now?"):
    sm.dispose()
sm.startQuest(parentID)
sm.warp(EDELSTEIN_TEMPORARY_AIRPORT)
sm.dispose()
