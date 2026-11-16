# 68555 [Sengoku Warriors] Grendel's Library - end
KANNA = 9131016
GRENDEL = 3003923
PARAM = 36

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

say(GRENDEL, "#face0#Ah, #bAthena#k sent you, did she? Let me see that letter.", True)
say(GRENDEL, "#face0#I see. You're having problems with scary demons.")
say(KANNA, "#face0#I thank you for your hospitality, talking beard, but I fear you are mistaken.")
say(KANNA, "#face0#I seek to find a way to stop the #rDemon King#k and return to my own land of Hinomaru.")
say(GRENDEL, "#face0#Dimensions are my area of expertise, but I don't know of any cases like yours.")
say(GRENDEL, "#face0#Nor do I know anything about Demon Kings.")
say(GRENDEL, "#face0#As for your trip through dimensions, I would classify it as a dimensional\r\n\r\n#btransfer#k.")
say(GRENDEL, "#face0#There's not much more I can say beyond that. Surprising, since I have catalogs of nearly every bit of information available in Maple World in that library. ")
say(KANNA, "#face0#It seems I have wasted your time.")
say(KANNA, "#face0#Do forgive me. You have been most kind.")
say(GRENDEL, "#face0#Don't lose heart. In spite of what I said, not everything in Maple World can be written or cataloged. Come to think of it, #bZipangu#k, where you were transferred, is also a transferred space from another dimension.")
say(GRENDEL, "#face0#It's unclear why #bZipangu#k was transferred, but I'm sure you will find the answer you seek in your travels.")
say(GRENDEL, "#face0#Wherever your answers are, I am certain you will find them when the time is right.")
sm.completeQuest(parentID)
sm.dispose()
