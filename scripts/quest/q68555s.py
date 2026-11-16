# 68555 [Sengoku Warriors] Grendel's Library - start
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

say(ATHENA, "#face0#Hm... There's a wizard named Grendel the Really Old at the Magic Library in #bEllinia#k.", True)
say(ATHENA, "#face0#He knows many mysteries about this world.")
say(ATHENA, "#face2#I'll write you a letter of introduction. If anyone can help you, it's #bGrendel the Really Old#k.")
say(KANNA, "#face0#Thank you for your assistance. Understood.")
say(ATHENA, "#face2#You could walk to #bEllinia#k, but it will be quicker to use the town's #bdimensional gate#k.")
sm.startQuestNoCheck(parentID)
sm.dispose()
