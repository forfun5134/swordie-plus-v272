# Honnou-ji Southern Gates (874010500): the charge; fifty Oda Soldiers fall and Full-on Attack is done.
from net.swordie.ms.connection.packet import UserPacket
FULL_ON_ATTACK_QUEST = 68535
ODA_SOLDIER = 9602579
KILLS = 50
LEVEL_UP_KILL = 5
TIME_LIMIT = 1200
NEXT_FIELD = 874010600
CLEAR_DELAY = 3000

sm.setInstanceTime(TIME_LIMIT, 874010021)
chr.write(UserPacket.scriptProgressMessage("Defeat all enemies and advance."))
for killed in range(1, KILLS + 1):
    sm.waitForMobDeath(ODA_SOLDIER)
    chr.write(UserPacket.scriptProgressMessage("Enemies Defeated: %d / %d" % (killed, KILLS)))
    if killed == LEVEL_UP_KILL:
        sm.addLevel(1)
sm.playSound("Party1/Clear", 100)
sm.showFieldEffect("monsterPark/clear", 0)
sm.completeQuestNoRewards(FULL_ON_ATTACK_QUEST)
sm.addLevel(2)
sm.invokeAfterDelay(CLEAR_DELAY, "warpInstanceOut", NEXT_FIELD, 0)
