# 68548 [Sengoku Warriors] Blind and Battered - end
KANNA = 9131016
MOURI = 9401182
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

say(KANNA, "#face0#I found these #bmilitary orders#k on the #rscouts#k.", True)
say(MOURI, "#face3#Hm... These orders...")
say(MOURI, "#face2#What's your plan, Oda? Are you really withdrawing from your #routpost#k altogether?")
say(MOURI, "#face0#Well, it doesn't matter. The tide has turned in our favor. If they want to abandon all of their supplies, we can use them to fortify #bHonnou-ji#k!")
say(MOURI, "#face0#This merits further investigate.")
sm.completeQuest(parentID)
sm.dispose()
