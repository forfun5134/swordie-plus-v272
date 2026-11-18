# id 30063 ([Mushroom Castle] She's On A Boat 1), field 106030500
BOARDED = "clear"
REWARD_EXP = 31215

sm.setSpeakerID(1302020) # James
sm.setParam(32)
sm.setColor(1)
sm.sendNext("I-I'm scared... Please help...")
sm.setQRValue(parentID, BOARDED, False)
if sm.completeQuestNoCheck(parentID):
    sm.giveExp(REWARD_EXP)
