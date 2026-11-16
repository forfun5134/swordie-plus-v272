# 58746 [Mushroom Shrine Tales] Oni Surprise - start
BOX_FLIP = 57
IBARAKI = 9112011
BOX_CLOSEABLE = 36
IBARAKI_9111002 = 9111002
PARAM_4 = 4
BORED_LOOKING_SPECTER = 9112007
RESTING_PLACE = 800022140

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Ibaraki! What brings you here?")
sm.setSpeakerType(4)
sm.setSpeakerID(IBARAKI)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI_9111002)
sm.sendSay("#face1#Hey there, pal. I was getting pretty bored standing around at the shrine, but I heard that something interesting was happening out here.")
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.sendSay("There's some kind of event going on but, the living aren't allowed to enter.")
sm.setSpeakerType(4)
sm.setParam(BOX_CLOSEABLE)
sm.setInnerOverrideSpeakerTemplateID(IBARAKI_9111002)
sm.sendSay("#face2#Huh. I've no problem with the undead starting up a club, but this seems a little suspicious to me.")
sm.sendSay("#face0#I mean, so far the spooks have told me that Nue returned from the afterlife to save the specters, and that he works some kind of miracles. I'm not saying it's a cult, but...")
sm.setParam(PARAM_4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
if not sm.sendAskYesNo("Hey you! Alive-person!\r\n(You will move to a battle map if you accept.)"):
    sm.dispose()
sm.warpInstanceIn(RESTING_PLACE, 0)
sm.dispose()
