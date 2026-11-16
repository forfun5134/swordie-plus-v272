# Third Drill Hall (993166560): Inner Darkness, 20 minutes, for the Advanced Knighthood trials (36507-36511)
from net.swordie.ms.loaders import MobData

INNER_DARKNESS = 8645283
INNER_DARKNESS_X = 0
INNER_DARKNESS_Y = 208
FIGHT_SECONDS = 1200

MobData.getMobInfoById(INNER_DARKNESS).setDeathScript("cygnus_trial_kill")
sm.createClock(FIGHT_SECONDS)
sm.spawnMob(INNER_DARKNESS, INNER_DARKNESS_X, INNER_DARKNESS_Y, False)
sm.dispose()
