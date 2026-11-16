# Old Memories : Second Memory (800024420)
SECOND_MEMORY = 58776
BOX_FLIP = 57
BOX = 37
GENKOU = 9111023
MEMORY_MOBS = ((9400071, 3), (9400072, 1))

if sm.hasQuestCompleted(SECOND_MEMORY):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX_FLIP)
sm.setColor(1)
sm.sendNext("Where am I now?")
sm.setParam(BOX)
sm.setInnerOverrideSpeakerTemplateID(GENKOU)
sm.sendSay("#face0#Where...? Where are they?")
sm.sendSay("#face0#I WILL DEVOUR YOU ALL!")
sm.sendSay("#face0#I'll chew your bones to dust, and then I'll deal with your friends!")
sm.setParam(BOX_FLIP)
sm.sendSay("I should get out of here!")
sm.sendSay("It looks like there's a way out to the left.")
sm.moveCameraBack(3000)
sm.lockInGameUI(False, True)
field = chr.getField()
for mob, count in MEMORY_MOBS:
    for i in range(count):
        pos = field.getRandomPosOnWalkableFoothold(30, False)
        sm.spawnMob(mob, pos.getX(), pos.getY())
sm.dispose()
