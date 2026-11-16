# Fox's Bluff : Foxwhisker Herb (800023120)
BOX_FLIP = 57
SUBORDINATE_1 = 9400041
SUBORDINATE_2 = 9400042
SUBORDINATES_1 = 15
SUBORDINATES_2 = 12

sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("(The place is filled with Yakuza... There's no way you're getting the herbs without going through them.)")
field = chr.getField()
for mob, count in ((SUBORDINATE_1, SUBORDINATES_1), (SUBORDINATE_2, SUBORDINATES_2)):
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMob(mob, pos.getX(), pos.getY())
sm.dispose()
