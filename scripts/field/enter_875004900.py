# Xuanshan Mountain Vantage (875004900): Yun Wu steps in (65947)
execfile("scripts/quest/_moxuan_story.py")
YUN_WU_MOB = 9601660
YUN_WU = 9401279
LATER_FIELD = 875003034
YUN_WUS_BETRAYAL = 65947
open_quest_map(YUN_WUS_BETRAYAL, [(YUN_WU_MOB, -300, 160)],
               [(MO_XUAN, "#face6#Stop!"), (YUN_WU, "#face1#...")])
sm.waitForMobDeath()
sm.warp(LATER_FIELD)
sm.dispose()
