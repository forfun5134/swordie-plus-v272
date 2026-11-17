# Hidden Street : Outskirts of Ludibrium (993166710): the Black Wing ambush of [Cygnus Knights] Wiz the Librarian
import time

QUEST_36513 = 36513
BLACK_WING_HENCHMAN = 9300428
HENCHMAN_SPAWNS = ((-134, 102), (166, 102), (366, 102), (566, 102), (766, 102))
FIGHT_SECONDS = 1200
AFTER_FIGHT_DELAY = 2.4
AMBUSH_OVER = 993166430

if sm.hasQuestCompleted(QUEST_36513):
    sm.dispose()
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
sm.warpFieldLaterIfStillIn(FIGHT_SECONDS * 1000, field.getInfo().getForcedReturn())
for x, y in HENCHMAN_SPAWNS:
    sm.spawnMob(BLACK_WING_HENCHMAN, x, y, False)
for i in range(len(HENCHMAN_SPAWNS)):
    sm.waitForMobDeath(BLACK_WING_HENCHMAN)
if not sm.hasQuest(QUEST_36513):
    sm.startQuestNoCheck(QUEST_36513)
sm.setQuestEx(QUEST_36513, "kill", "1")
time.sleep(AFTER_FIGHT_DELAY)
sm.warp(AMBUSH_OVER)
sm.dispose()
