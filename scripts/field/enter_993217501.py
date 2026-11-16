# Barrier Between Worlds : Somewhere in the Barrier Between Worlds (993217501)
MERGED_DIMENSION = 38601
ADVANCEMENT_DONE = 38612
BARRIER_BETWEEN_WORLDS = 993217480
ENIGMATIC_ERDAS = 8645390
UNSTABLE_ERDAS = 8645391
UNSTABLE_COUNT = 5
ENIGMATIC_COUNT = 5
FIGHT_SECONDS = 1200

if sm.hasQuest(MERGED_DIMENSION) or sm.hasQuestCompleted(MERGED_DIMENSION):
    sm.warp(BARRIER_BETWEEN_WORLDS, 0)
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
sm.warpFieldLaterIfStillIn(FIGHT_SECONDS * 1000, field.getInfo().getForcedReturn())
sm.chatScript("You must eliminate all the enemies before you can move to the next stage.")
total = UNSTABLE_COUNT + ENIGMATIC_COUNT
for mob, count in ((UNSTABLE_ERDAS, UNSTABLE_COUNT), (ENIGMATIC_ERDAS, ENIGMATIC_COUNT)):
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMob(mob, pos.getX(), pos.getY())
for killed in range(1, total + 1):
    sm.waitForMobDeath(UNSTABLE_ERDAS, ENIGMATIC_ERDAS)
    sm.chatScript("Enemies Defeated: %d/%d" % (killed, total))
sm.startQuestNoCheck(MERGED_DIMENSION)
sm.startQuestNoCheck(ADVANCEMENT_DONE)
sm.warp(BARRIER_BETWEEN_WORLDS, 0)
sm.dispose()
