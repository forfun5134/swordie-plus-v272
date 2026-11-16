# Hidden Street : Hoblin's Hideout (993217347)
import time

MASTER_HOBLIN = 8645288
FIGHT_SECONDS = 1200
AFTER_FIGHT = 993217312

field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
sm.warpFieldLaterIfStillIn(FIGHT_SECONDS * 1000, field.getInfo().getForcedReturn())
sm.chatScript("Defeat the monsters.")
sm.waitForMobDeath(MASTER_HOBLIN)
time.sleep(2)
sm.warpInstanceOut(AFTER_FIGHT, 0)
sm.dispose()
