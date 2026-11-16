# Guild Castle : Duke's Office (870001110) - two minutes against Grader's puppet, then the defeat scene
from net.swordie.ms.enums import ClockType
from net.swordie.ms.world.field import Clock
HUNT_QUEST = 66656
PREVIOUS_QUEST = 66655
OFFICE = 870001001
DEFEAT_SCENE = 870001009
PUPPET = 9601939
PUPPET_X = 430
PUPPET_Y = -1
TIME_LIMIT_SECONDS = 120

if not sm.hasQuestCompleted(PREVIOUS_QUEST) or sm.hasQuest(HUNT_QUEST) or sm.hasQuestCompleted(HUNT_QUEST):
    sm.warpInstanceOut(OFFICE, 0)
    sm.dispose()
sm.spawnMob(PUPPET, PUPPET_X, PUPPET_Y, False)
Clock(ClockType.SecondsClock, sm.getField(), TIME_LIMIT_SECONDS, "warpInstanceOut", DEFEAT_SCENE, 0)
sm.dispose()
