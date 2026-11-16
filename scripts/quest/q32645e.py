# 32645 [Grand Athenaeum] Suspicions Rising - end
PARAM_17 = 17

sm.setSpeakerType(3)
sm.setParam(PARAM_17)
sm.sendNext("The ultimate light can only be found in the ultimate darkness... Is this what you meant, White Mage?")
sm.sendSay("(Your blood feels cold.\r\n...You can't jump to conclusions, but the evidence is clear.)")
if sm.completeQuest(parentID):
    sm.giveExp(77904)
sm.dispose()
