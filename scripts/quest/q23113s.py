# 23113 Surl's Request 2 - start: the disguise scene (931000460) starts the quest
execfile("scripts/quest/_edelstein_resistance.py")

SOMEWHERE_IN_EDELSTEIN = 931000460

line(CLAUDINE, "#face2#I already have some of the #p2152010# potion at the hideout. We've used it in the past as well.", True)
if accept(CLAUDINE, CLAUDINE_RESISTANCE, "#face2##bDrink it and then go to Watchman #p2152016# while pretending to be #p2152010##k. Make sure you fool him."):
    sm.warp(SOMEWHERE_IN_EDELSTEIN)
sm.dispose()
