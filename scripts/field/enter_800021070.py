# Oni Forest : Gyuki's Rest (800021050)
GYUKI = 9400034
FIGHT_SECONDS = 1800
STOPPING_GYUKI = 58734
GYUKI_S_REST = 800021109

if not sm.hasQuest(STOPPING_GYUKI):
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
pos = field.getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(GYUKI, pos.getX(), pos.getY())
sm.waitForMobDeath(GYUKI)
sm.warpInstanceOut(GYUKI_S_REST, 0)
sm.dispose()
