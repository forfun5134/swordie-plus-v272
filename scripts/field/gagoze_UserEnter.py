# Zipangu : Forest of Oblivion (800025100)
GREAT_AND_TERRIBLE_GENKOU = 58781
GENKOU_BOSS = 9400050
FOREST_OF_OBLIVION = 800025003
TIME_LIMIT = 1800

if sm.hasQuestCompleted(GREAT_AND_TERRIBLE_GENKOU):
    sm.dispose()
sm.setInstanceTime(TIME_LIMIT, FOREST_OF_OBLIVION)
field = chr.getField()
pos = field.getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(GENKOU_BOSS, pos.getX(), pos.getY())
sm.waitForMobDeath(GENKOU_BOSS)
sm.playSound("Party1/Clear", 100)
sm.setQuestEx(GREAT_AND_TERRIBLE_GENKOU, "clear", "1")
sm.warpInstanceOut(FOREST_OF_OBLIVION, 0)
sm.dispose()
