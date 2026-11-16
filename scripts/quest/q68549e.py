# 68549 [Sengoku Warriors] Skirmishes at the Shrine - end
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

say(MOURI, "#face1#I doubt they'll be able to muster an attack now. Good work.", True)
sm.completeQuest(parentID)
sm.dispose()
