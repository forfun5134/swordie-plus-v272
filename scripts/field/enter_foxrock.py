# Fox's Bluff : The Rock Pile (800023100)
BOX_FLIP = 57
STOMPIN_ROCK = 4034873
GOLEM = 9400074
GOLEMS_AT_ONCE = 10
ROCKS_NEEDED = 30

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(Well, Izuna wasn't kidding. Those really are 'piles of rocks.')")
sm.sendPrev("(I bet rocks from Golems will be really sturdy. 30 should be enough.)")
field = chr.getField()
for i in range(GOLEMS_AT_ONCE):
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(GOLEM, pos.getX(), pos.getY())
while sm.getQuantityOfItem(STOMPIN_ROCK) < ROCKS_NEEDED:
    sm.waitForMobDeath(GOLEM)
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(GOLEM, pos.getX(), pos.getY())
sm.dispose()
