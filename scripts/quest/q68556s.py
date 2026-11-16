# 68556 [Sengoku Warriors] Touch of Chaos - start
KANNA = 9131016
ATHENA = 9131012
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

say(ATHENA, "#face1##b#h0##k, I received a report of someone who looks like he came from the same place as you.", True)
say(ATHENA, "#face1#He had a long ponytail and carried a sword taller than he was.")
say(ATHENA, "#face1#Is he a friend of yours, #b#h0##k?")
say(KANNA, "#face1#But only Hayato and I have been dispatched from #bZipangu#k.")
say(KANNA, "#face1#I need to look into it for myself, but I suspect he's allied himself with the #rOda army#k.")
say(ATHENA, "#face0#...I'm relieved, in a way. If you'd answered otherwise, I'd be worried I was wrong to trust you.")
say(ATHENA, "#face1#There's a group called the #rBlack Wings#k who are secretly plotting the return of the #rBlack Mage#k. We've been keeping an eye on them, and that's where we spotted someone in an outfit like yours contacting a #rBlack Wing Boss#k.")
say(KANNA, "#face1#He may be seeking allies for the #rOda army#k.")
say(KANNA, "#face1#An alliance between the #rBlack Wings#k and the #rOda army#k... That would be bad for everyone. I will investigate.")
say(ATHENA, "#face2#Thank you. I'll leave it in your hands.")
sm.startQuestNoCheck(parentID)
sm.warp(874010028)
sm.dispose()
