# Hidden Street : Strange Path (993217317)
import time

STARLING_NPC = 1541304
LORD_SKELETON = 8645287
FIGHT_SECONDS = 1200
AFTER_FIGHT = 993217311

field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
sm.warpFieldLaterIfStillIn(FIGHT_SECONDS * 1000, field.getInfo().getForcedReturn())
starling = sm.sendNpcController(STARLING_NPC, -500, 160, False)
sm.showNpcSpecialActionByObjectId(starling, "summon", 0)
sm.showNpcSpecialActionByObjectId(starling, "stand1", -1)
sm.chatScript("Defeat the monsters.")
sm.waitForMobDeath(LORD_SKELETON)
time.sleep(2)
sm.sendNpcController(starling, False)
sm.warpInstanceOut(AFTER_FIGHT, 0)
sm.dispose()
