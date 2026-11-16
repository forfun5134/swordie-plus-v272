# Grieving Grotto : Escape (800022430)
import time

GIANT_SPECTER = 9400040
CAUGHT_RED_HANDED = 58751
CHASE_SECONDS = 90
THE_ESCAPE = 800022430
AUDIENCE_CHAMBER = 800022010

if not sm.hasQuest(CAUGHT_RED_HANDED):
    sm.dispose()
sm.createClock(0, 0, CHASE_SECONDS)
pos = chr.getField().getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(GIANT_SPECTER, pos.getX(), pos.getY())
time.sleep(CHASE_SECONDS)
if sm.getFieldID() == THE_ESCAPE:
    sm.warpInstanceOut(AUDIENCE_CHAMBER, 0)
sm.dispose()
