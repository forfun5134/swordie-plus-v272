# Near Momijigaoka (874010400): the ambush; sixteen Oda Ninja fall and Gathering Allies is done.
from net.swordie.ms.connection.packet import UserPacket
GATHERING_ALLIES_QUEST = 68534
ODA_NINJA = 9602578
NINJAS = ((-770, -58), (-600, -58), (-435, -58), (-310, -58), (-880, 32), (-715, 32), (-550, 32), (-390, 32),
          (-225, 32), (-10, 32), (260, 32), (380, 32), (510, 32), (635, 32), (1055, 32), (1170, 32))
TIME_LIMIT = 1200
NEXT_FIELD = 874010020
CLEAR_DELAY = 3000

sm.setInstanceTime(TIME_LIMIT, 874010019)
chr.write(UserPacket.scriptProgressMessage("Defeat all enemies."))
for x, y in NINJAS:
    sm.spawnMob(ODA_NINJA, x, y, False)
for killed in range(len(NINJAS)):
    sm.waitForMobDeath(ODA_NINJA)
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.completeQuestNoRewards(GATHERING_ALLIES_QUEST)
sm.addLevel(1)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", NEXT_FIELD, 0)
