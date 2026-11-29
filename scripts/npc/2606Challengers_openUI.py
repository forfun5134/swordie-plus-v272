# Challenger World (Event List tab 1, row 0): its window on UIMake 1799, with the point records and weekly missions.
from net.swordie.ms.client.character.challenger import ChallengerMissions, ChallengerWorld

ChallengerMissions.syncShopPoints(chr)
ChallengerWorld.syncWeekly(chr)
# the seasonal rows show CLEAR from 600551, which this path must send too (the Event List path does)
ChallengerMissions.syncSeasonalDone(chr)
sm.openUI(1799)
