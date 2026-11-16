# Guild Castle : Duke's Office (870001100) - 50 of Grader's subordinates in 20 minutes
from net.swordie.ms.connection.packet import UserPacket
from net.swordie.ms.enums import ClockType
from net.swordie.ms.world.field import Clock
HUNT_QUEST = 66656
PREVIOUS_QUEST = 66655
STORY = 66704
OFFICE = 870001001
HUNT_DONE = 870001008
KILLS_NEEDED = 50
TIME_LIMIT_SECONDS = 1200

if not sm.hasQuestCompleted(PREVIOUS_QUEST) or sm.hasQuest(HUNT_QUEST) or sm.hasQuestCompleted(HUNT_QUEST):
    sm.warpInstanceOut(OFFICE, 0)
    sm.dispose()
kills = 0
sm.setQuestEx(STORY, "count", "0")
Clock(ClockType.SecondsClock, sm.getField(), TIME_LIMIT_SECONDS, "warpInstanceOut", OFFICE, 0)
while kills < KILLS_NEEDED:
    sm.waitForMobDeath()
    kills += 1
    sm.setQuestEx(STORY, "count", str(kills))
    chr.write(UserPacket.scriptProgressMessage("Enemies Defeated: %d/%d" % (kills, KILLS_NEEDED)))
sm.warpInstanceOut(HUNT_DONE, 0)
sm.dispose()
