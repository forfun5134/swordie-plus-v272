# 68561 [Alliance] Invitation to Ereve - start
BOX_CLOSEABLE = 36
SAKUNO = 9401178
KANNA = 9131015
PRINCESS_SAKUNO = 9130021
EREVE_STATION = 874010035

sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendNext("#face0##b#h0##k, have you heard of Empress Cygnus?")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendSay("#face0#Yes. She's highly respected throughout Maple World, and many people have come to rely on her.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face0#She's forming an alliance of all the powers in Maple World to stand against the Black Mage.")
sm.sendSay("#face0#Apparently, they would like to meet with us, as well.")
sm.setSpeakerType(4)
sm.setSpeakerID(PRINCESS_SAKUNO)
if not sm.sendAskYesNo("#face0#This is something I had better see to personally. Will you go with me?"):
    sm.dispose()
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(KANNA)
sm.sendNext("#face0#Of course, Princess.")
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(SAKUNO)
sm.sendSay("#face0#Good. I've been looking for an excuse to explore Maple World. Let's meet in Ereve.")
sm.startQuest(parentID)
sm.warp(EREVE_STATION)
sm.dispose()
