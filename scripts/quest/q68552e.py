# 68552 [Sengoku Warriors] Local Help - end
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

say(KENSHIN, "#face0#You arrived sooner than expected.", True)
sm.completeQuest(parentID)
sm.dispose()
