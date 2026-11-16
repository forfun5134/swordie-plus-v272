# Hidden Street : Small Bridge (993166050), own copy: Olive, A Criminal? (36309). Beat Olive within the time limit;
# winning leads to Ereve Small Bridge 3 (993166005), running out of time or dying lands back at the Bowman
# Instructional School, where the quest can be forfeited and taken again.
OLIVE_MOB = 8645260
OLIVE = 1541024
QUEST = 36309
BOWMAN_SCHOOL = 100000201
SMALL_BRIDGE_END = 993166005
TIME_LIMIT_SECONDS = 1200
OLIVE_X = 2005
OLIVE_Y = 10
POPUP_MS = 2500
EXIT_DELAY_MS = 2000

if chr.getInstance() is not None and sm.hasQuest(QUEST):
    sm.setInstanceTime(TIME_LIMIT_SECONDS, BOWMAN_SCHOOL)
    sm.addPopUpSay(OLIVE, POPUP_MS, "#face3#Okay, I guess we're doing this...", "")
    if not sm.hasMobById(OLIVE_MOB):
        sm.spawnMob(OLIVE_MOB, OLIVE_X, OLIVE_Y, False)
    sm.waitForMobDeath(OLIVE_MOB)
    sm.invokeAfterDelay(EXIT_DELAY_MS, "warpInstanceOut", SMALL_BRIDGE_END, 0)
elif chr.getInstance() is None:
    sm.warp(BOWMAN_SCHOOL)
