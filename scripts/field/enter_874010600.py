# Honnou-ji Temple Plaza (874010600): the Demon's Lair; fifty-three Oda Captains fall and the quest is done.
DEMONS_LAIR_QUEST = 68536
ODA_CAPTAIN = 9602580
KILLS = 53
TIME_LIMIT = 1162
NEXT_FIELD = 874010022
CLEAR_DELAY = 3000

sm.setInstanceTime(TIME_LIMIT, 874010021)
for killed in range(KILLS):
    sm.waitForMobDeath(ODA_CAPTAIN)
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.completeQuestNoRewards(DEMONS_LAIR_QUEST)
sm.addLevel(1)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", NEXT_FIELD, 0)
