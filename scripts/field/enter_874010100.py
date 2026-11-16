# Honnou-ji Alleyway (874010100): five Oda Spirit Walkers; the fight completes The Path of the Spirit Walker.
from net.swordie.ms.connection.packet import UserPacket
PATH_OF_THE_SPIRIT_WALKER_QUEST = 68526
ODA_SPIRIT_WALKER = 9602575
SPAWN_Y = 32
SPAWN_X = (-295, -120, 60, 235, 435)
TIME_LIMIT = 1200
ALLEYWAY = 874010007
SHIKIGAMI_HAUNTING_FIRST_HIT = 40021183
CLEAR_DELAY = 3000

sm.giveSkill(SHIKIGAMI_HAUNTING_FIRST_HIT)
sm.setInstanceTime(TIME_LIMIT, ALLEYWAY)
chr.write(UserPacket.scriptProgressMessage("Move by using the directional and jump keys."))
chr.write(UserPacket.scriptProgressMessage("Defeat the Oda Spirit Walkers with basic attacks."))
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/0/front_particle", "animation", "00")
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/1/fire_particle_01", "animation", "01")
sm.spineScreen(False, True, True, 0, "Effect/Direction17.img/effect/ark/fire/2/fire_particle_02", "animation", "02")
for x in SPAWN_X:
    sm.spawnMob(ODA_SPIRIT_WALKER, x, SPAWN_Y, False)
for killed in range(len(SPAWN_X)):
    sm.waitForMobDeath(ODA_SPIRIT_WALKER)
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.completeQuestNoRewards(PATH_OF_THE_SPIRIT_WALKER_QUEST)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", ALLEYWAY, 0)
