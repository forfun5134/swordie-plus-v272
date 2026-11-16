# Grieving Grotto : Corridor 2 (800022320)
SKELETAL_SAMURAI = 9400038
PATROL_COUNT = 3
INFILTRATE_GRIEVING_GROTTO = 58750
UNDER_COVER = "underCover"
STEP = "3"

if not sm.hasQuest(INFILTRATE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_GRIEVING_GROTTO, UNDER_COVER, STEP)
field = chr.getField()
for i in range(PATROL_COUNT):
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(SKELETAL_SAMURAI, pos.getX(), pos.getY())
sm.dispose()
