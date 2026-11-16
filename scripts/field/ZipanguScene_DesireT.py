# Old Memories : First Memory (800024400)
FIRST_MEMORY = 58775
BOX_FLIP = 57
MANIFESTATION_OF_ANGUISH = 9400060
LOST_MEMORY = 800024004

if sm.hasQuestCompleted(FIRST_MEMORY):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Where am I? Is this... Tengu's memory?")
sm.lockInGameUI(False, True)
field = chr.getField()
pos = field.getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(MANIFESTATION_OF_ANGUISH, pos.getX(), pos.getY())
sm.waitForMobDeath(MANIFESTATION_OF_ANGUISH)
sm.completeQuestNoCheck(FIRST_MEMORY)
sm.playSound("Party1/Clear", 100)
sm.warpInstanceOut(LOST_MEMORY, 0)
sm.dispose()
