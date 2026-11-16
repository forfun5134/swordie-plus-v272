# 41114 I Just Want To Be Pretty - end
NATALIE = 2430018
PARAM_2 = 2

sm.setSpeakerType(4)
sm.setSpeakerID(NATALIE)
selection = sm.sendNext("Did you meet them? Who do you think is better?\r\n#b#L0#Dr. Feeble#l\r\n#b#L1#Denma#l")
if selection != 0:
    sm.dispose()
sm.setParam(PARAM_2)
sm.sendNext("Dr. Feeble promised to make his clients as beautiful as Areda, the fairy queen of the southern desert.")
sm.setParam(0)
sm.sendSay("What? Areda the fairy queen? That name itself makes me feel beautiful already. I must go to Dr. Feeble!")
sm.completeQuest(parentID)
sm.giveExp(900000)
sm.dispose()
