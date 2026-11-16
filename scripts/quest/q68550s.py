# 68550 [Sengoku Warriors] Tailing Haruaki - start
KANNA = 9131016
KENSHIN = 9401181
PARAM = 37

def say(speaker, text, first=False):
    sm.setSpeakerType(3)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(speaker)
    sm.setParam(PARAM)
    if first:
        sm.sendNext(text)
    else:
        sm.sendSay(text)

say(KENSHIN, "#face2##b#h0##k, I heard that you're headed out beyond Honnou-ji.", True)
say(KANNA, "#face0#That's right.")
say(KENSHIN, "#face2#We've run into #bpeople from this world#k in that direction. Some of them mentioned something about a #bFox God#k.")
say(KANNA, "#face0#A #bFox God#k... You don't mean...?")
say(KENSHIN, "#face2#Right. It could be connected to #bthe Great Spirit Walker, Haruaki#k.")
say(KENSHIN, "#face2#We've been here for months, but we still don't know what became of him.")
say(KENSHIN, "#face0#The #bSengoku Warriors#k could use his help. If you learn anything while you're out there, let me know.")
say(KANNA, "#face0#Understood.")
sm.startQuestNoCheck(parentID)
sm.dispose()
