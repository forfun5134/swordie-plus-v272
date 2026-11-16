# Grieving Grotto : Entryway (800022300)
SKELETAL_SAMURAI = 9400038
PATROL_COUNT = 3
INFILTRATE_GRIEVING_GROTTO = 58750
UNDER_COVER = "underCover"
STEP = "1"
BOX_FLIP = 57

if not sm.hasQuest(INFILTRATE_GRIEVING_GROTTO):
    sm.dispose()
sm.setQuestEx(INFILTRATE_GRIEVING_GROTTO, UNDER_COVER, STEP)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendSayOkay("(We need to sneak our way past all of the patrols.)")
field = chr.getField()
for i in range(PATROL_COUNT):
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(SKELETAL_SAMURAI, pos.getX(), pos.getY())
sm.dispose()
