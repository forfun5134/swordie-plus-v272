# 32648 [Grand Athenaeum] Stormy Chase - end
CRYSTAL_OF_LIGHT = 2510022
PARAM_16 = 16

sm.setSpeakerType(4)
sm.setSpeakerID(CRYSTAL_OF_LIGHT)
sm.sendNext("You see a light. It might be the purest light you've ever seen, wiping away all your pain and fear and naughty thoughts.")
sm.setSpeakerType(3)
sm.setParam(PARAM_16)
sm.sendSay("This light... Is it from the White Mage?\r\nDid he leave a trail of light for me to follow?")
sm.setSpeakerType(4)
sm.setParam(0)
sm.sendSay("The crystal's light is fading. Like what happened to the White Mage...")
if sm.completeQuest(parentID):
    sm.giveExp(233711)
sm.dispose()
