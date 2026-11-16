# 38829 [Heliseum] Blue Dragon Cannon Maintenance
EDEA = 3001000

sm.setSpeakerType(4)
sm.setSpeakerID(EDEA)
sm.sendNext("Did you get the high quality oil?")
sm.sendSay("That's the right stuff. Thank you so much. We'll be able to use the Blue Dragon Cannon soon.")
sm.completeQuestNoRewards(parentID)
sm.giveExp(917224)
sm.dispose()
