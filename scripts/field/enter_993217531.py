# Barrier Between Worlds : Somewhere in the Barrier Between Worlds (993217531)
NEW_ERDA = 38602
COLLAPSING_ERDAS = 8645392
FIGHT_SECONDS = 1200
AFTER_THE_FIGHT = 993217488
BARRIER_BETWEEN_WORLDS = 993217480

if not sm.hasQuest(NEW_ERDA):
    sm.warp(BARRIER_BETWEEN_WORLDS, 0)
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
sm.warpFieldLaterIfStillIn(FIGHT_SECONDS * 1000, field.getInfo().getForcedReturn())
sm.chatScript("Stop the Collapsing Erdas.")
pos = field.getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(COLLAPSING_ERDAS, pos.getX(), pos.getY())
sm.waitForMobDeath(COLLAPSING_ERDAS)
sm.warp(AFTER_THE_FIGHT, 0)
sm.dispose()
