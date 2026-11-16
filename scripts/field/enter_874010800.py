# Golem's Temple : Francis's Hideout (874010800): one Puppet Shaman falls and Touch of Chaos is done.
from net.swordie.ms.connection.packet import UserPacket
TOUCH_OF_CHAOS_QUEST = 68556
PUPPET_SHAMAN = 9421564
PUPPET_X = -64
PUPPET_Y = 0
TIME_LIMIT = 1200
FAIL_FIELD = 874010028
NEXT_FIELD = 874010029
CLEAR_DELAY = 3000

sm.setInstanceTime(TIME_LIMIT, FAIL_FIELD)
chr.write(UserPacket.scriptProgressMessage("Defeat Francis."))
sm.spawnMob(PUPPET_SHAMAN, PUPPET_X, PUPPET_Y, False)
sm.waitForMobDeath(PUPPET_SHAMAN)
sm.playSound("Party1/Cleard", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.completeQuestNoRewards(TOUCH_OF_CHAOS_QUEST)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", NEXT_FIELD, 0)
