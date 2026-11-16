# Empress Road : Knights Test Site 2 (993166406) - Kiku's tests: the monsters come back out when a test is still open after re-entering
FIRST_TEST = 36456
FIRST_MOB = 8645270
SECOND_TEST = 36458
SECOND_MOB = 8645286
FEATHER = 4036882
FEATHER_COUNT = 3
MOB_Y = 80
MOB_SPOTS = (-330, -230, 160)

if sm.hasQuest(FIRST_TEST) and not sm.isComplete(FIRST_TEST):
    mob = FIRST_MOB
elif sm.hasQuest(SECOND_TEST) and sm.getQuantityOfItem(FEATHER) < FEATHER_COUNT:
    mob = SECOND_MOB
else:
    sm.dispose()
for x in MOB_SPOTS:
    sm.spawnMob(mob, x, MOB_Y, False)
sm.dispose()
