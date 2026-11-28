# East Pantheon Border : Specter Battleground (993166250), own copy: The Fox-Eared People (36328). Rondo comes along;
# the map's own Specters keep coming back, and 50 of them in 20 minutes sets the quest's kill flag, then back to
# Pantheon to talk to Rondo (q36328e.py).
from net.swordie.ms.connection.packet import UserPacket
from net.swordie.ms.connection.packet.field import FieldPacket
from net.swordie.ms.world.field import ClockPacket

QUEST = 36328
PANTHEON = 400000000
RONDO = 8645268
RONDO_X = 0
RONDO_Y = 29
BATTLE_HOUND = 8645265
TAMER = 8645266
SHIELDBEARER = 8645267
KILLS_NEEDED = 50
TIME_LIMIT_SECONDS = 1200
WARP_DELAY_MS = 2300

if chr.getInstance() is not None and sm.hasQuest(QUEST) and sm.getQRValue(QUEST, "kill") != "1":
    sm.setInstanceTime(TIME_LIMIT_SECONDS, PANTHEON)
    sm.spawnMob(RONDO, RONDO_X, RONDO_Y, False)
    chr.write(FieldPacket.clock(ClockPacket.pauseTimer(False, TIME_LIMIT_SECONDS, 0)))
    kills = 0
    while kills < KILLS_NEEDED:
        sm.waitForMobDeath(BATTLE_HOUND, TAMER, SHIELDBEARER)
        kills += 1
        chr.write(UserPacket.scriptProgressMessage("Enemies Defeated: %d/%d" % (kills, KILLS_NEEDED)))
    sm.setQRValue(QUEST, "kill", "1")
    sm.setQRValue(QUEST, "fail", "0")
    sm.invokeAfterDelay(WARP_DELAY_MS, "warpInstanceOut", PANTHEON, 0)
sm.dispose()
