# Honnou-ji Temple (874010700): the boss of Night of Monsters; beaten, the quest's last step is done.
from net.swordie.ms.connection.packet import UserPacket
BOSS = 9602581
BOSS_X = 305
BOSS_Y = 146
TIME_LIMIT = 1200
NEXT_FIELD = 874010024
CLEAR_DELAY = 3000

sm.setInstanceTime(TIME_LIMIT, 874010023)
chr.write(UserPacket.scriptProgressMessage("Defeat Takigawa Kazumasu."))
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/0/front_particle", "animation", "00")
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/1/fire_particle_01", "animation", "01")
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/2/fire_particle_02", "animation", "02")
sm.spawnMob(BOSS, BOSS_X, BOSS_Y, False)
sm.waitForMobDeath(BOSS)
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", NEXT_FIELD, 0)
