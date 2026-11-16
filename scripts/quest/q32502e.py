# 32502 [Kritias] Audience with the Princess - end
NPC_2232007 = 2232007
PARAM_4 = 4
NPC_2232008 = 2232008
KRITIAS_THE_IMPLACABLE_MAID = 32503
MARKETPLACE = 241000100

sm.setSpeakerType(4)
sm.setSpeakerID(NPC_2232007)
sm.sendNext("#b(You spot a girl in a marvelous dress. She seems uncomfortable. Is this the princess?)#k")
sm.sendSay("...Y-yes? Can I h-help you?")
sm.setParam(PARAM_4)
sm.setInnerOverrideSpeakerTemplateID(NPC_2232008)
sm.sendSay("Halt! I don't know who you are, but I cannot allow you to approach Her Highness without a permission!")
sm.completeQuest(parentID)
sm.startQuest(KRITIAS_THE_IMPLACABLE_MAID)
sm.warp(MARKETPLACE)
sm.dispose()
