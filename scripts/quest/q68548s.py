# 68548 [Sengoku Warriors] Blind and Battered - start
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

say(MOURI, "#face0#We may have captured #bHonnou-ji#k, but #rOda's scouts#k are still skulking about the area.", True)
say(KANNA, "#face1#Even after the rest of the #rOda forces#k retreated?")
say(MOURI, "#face2#They're likely here to collect their injured soldiers and #rkeep an eye#k on us.")
say(MOURI, "#face0#There's no reason to give them that opportunity. Blind #rthe eyes of the Oda army#k.")
say(KANNA, "#face0#Understood.")
say(MOURI, "#face3#Return once you've defeated the #rOda Scouts#k around Honnou-ji.")
sm.startQuestNoCheck(parentID)
sm.dispose()
