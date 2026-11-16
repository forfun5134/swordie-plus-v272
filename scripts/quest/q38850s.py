# 38850 [Heliseum] Western Castle Situation
EDEA = 3001100

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("...I'm sorry. I didn't mean to get emotional. ")
sm.sendSay("Now, that's the east side guardian taken care of, but I don't know much about the west side guardian. The old guardian was #rVictor, the artist#k, but as far as I know, he died about a month before Magnus attacked.")
if sm.sendAskAccept2("First, go to the #b2nd floor of the workshop on the west side of the castle#k and see what kind of #rmonsters#k there are. Hunt about #r50#k of them, just to get a feel for what we're up against. If those monsters happen to look like Victor's creations...that could mean he's still there.\r\n\r\n#e#r* You will move to the quest map automatically upon accepting.#k"):
    sm.startQuest(parentID)
sm.dispose()
