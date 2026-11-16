# 38829 [Heliseum] Blue Dragon Cannon Maintenance
EDEA = 3001000
RED_SPEEYOR_S_PASTURE = 401010200

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("The amplifier hasn't been installed yet, but the other parts of the Blue Dragon Cannon have been completed. I think we'll be able to put it into practice soon.")
sm.sendSay("But in order for the Blue Dragon Cannon to run more smoothly, we need a little more #bhigh quality oil#k. Can you get it?")
if sm.sendAskAccept2("I heard that we could get animal oil from #b#m401010200##k's #r#o2400101##k. It'll take some time to process it, but we have no choice. Can you collect #b50 dollops#k of #bhigh quality oil#k? Good luck."):
    sm.startQuest(parentID)
    sm.warp(RED_SPEEYOR_S_PASTURE)
sm.dispose()
