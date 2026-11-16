# 68553 [Sengoku Warriors] First Contact - start
KANNA = 9131016
KENSHIN = 9401181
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

say(KENSHIN, "#face2#The shamaness over there is in charge of this shrine.", True)
say(KENSHIN, "#face2##bHaruaki#k and I introduced ourselves first, but we haven't learned anything yet. Thankfully, we all seem to speak the same language, at least.")
say(KENSHIN, "#face0#Why don't you #bintroduce#k yourself as well?")
sm.startQuestNoCheck(parentID)
sm.dispose()
