# 1572 [Azwan] Azwan, the Ancient City
GARDIN = 2181000

sm.setSpeakerType(4)
sm.setSpeakerID(GARDIN)
sm.sendNext("I've heard of you. It's an honor to work alongside the one they call 'the hope of the Alliance.' Now, about the mission...")
sm.sendSay("Do you see the #bObelisk#k over there? It's a symbol of Azwan. We established a base here to study the ruins of the city, but...")
if sm.sendAskAccept2("We haven't made much progress. We know there's something down there, but the #rentrance is blocked#k. I'd explain exactly what I mean, but it's quicker if you just #btry entering through the Obelisk#k."):
    sm.startQuest(parentID)
    sm.sendSayOkay("The #bentrance#k to the underground is in front of the Obelisk, but it's blocked. Go see for yourself. ")
sm.dispose()
