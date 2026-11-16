# 32516 [Kritias] Hint from the Mask - end
NPC_2232011 = 2232011
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(NPC_2232011)
sm.sendNext("Aren't you the visitor from the other world? What brings you here? (Bernhardt talks to you delightfully, not knowing what you're planning to do.)")
sm.setParam(PARAM_2)
sm.sendSay("#b(The masked man is the most suspicious person in town. But he gave you a quest, so he's got to be on the level, right?)#k")
sm.completeQuest(parentID)
sm.dispose()
