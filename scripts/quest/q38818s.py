# 38818 [Heliseum] Military Might - More Soldier Sparring
EDEA = 3001000
RECLAMATION_HQ_TRAINING_ROOM = 993167540

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Some of our soldiers here are #bpretty keen to spar with you#k. Looks like all the excitement has the side benefit of boosting morale!")
sm.sendSay("And it's hard to ignore such an impassioned petition. Not only will it help training, but it'll also #bboost the morale of the soldiers#k. What could be more reassuring than knowing that someone as strong as you is on their side?")
if sm.sendAskAccept2("I'm sorry to ask you this, but... Can you help train the soldiers one more time? If you accept, I'll prepare for sparring.\r\n\r\n#e#r* If you accept, you will move to the relevant field.#k"):
    sm.startQuest(parentID)
    sm.warp(RECLAMATION_HQ_TRAINING_ROOM)
sm.dispose()
