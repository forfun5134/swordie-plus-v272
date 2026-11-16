# Sakura's Treasure : Fox's Bluff (800023200)
BOX_FLIP = 57
BERSERK_ONI = 9400032
CRAZED_ONI = 9400031
SUSPICIOUS_ONI = 9400033
ONI_TOY_THIEF = 9400070
ONI = ((BERSERK_ONI, 6), (CRAZED_ONI, 5), (SUSPICIOUS_ONI, 6), (ONI_TOY_THIEF, 1))

sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.zoomCamera(1500, 1500, 1000, 525, -1200)
sm.sendDelay(3000)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Hmm... it looks like that one has it.")
sm.zoomCamera(1500, 1000, 1000, 400, -235)
sm.sendDelay(3000)
sm.sendNext("There's too many Oni nearby. Is there any way other way besides fighting?")
sm.sendDelay(2000)
sm.moveCameraBack(0)
sm.lockInGameUI(False, True)
field = chr.getField()
for mob, count in ONI:
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMob(mob, pos.getX(), pos.getY())
sm.dispose()
