# Grieving Grotto : Corridor 1 (800022310)
SKELETAL_SAMURAI = 9400038
PATROL_COUNT = 4
INFILTRATE_GRIEVING_GROTTO = 58750
UNDER_COVER = "underCover"
STEP = "2"

if not sm.hasQuest(INFILTRATE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_GRIEVING_GROTTO, UNDER_COVER, STEP)
field = chr.getField()
for i in range(PATROL_COUNT):
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(SKELETAL_SAMURAI, pos.getX(), pos.getY())
sm.dispose()
