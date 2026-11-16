# Grieving Grotto : Resting Place (800022140)
BORED_LOOKING_SPECTER = 9112007
BOX_CLOSEABLE = 36
RESTING_PLACE = 800022004
SKELETAL_SAMURAI = 9400046
SAMURAI_COUNT = 5
FIGHT_SECONDS = 300
AFTER_KILL_DELAY = 13700
ONI_SURPRISE = 58746

if sm.hasQuestCompleted(ONI_SURPRISE):
    sm.dispose()
sm.completeQuestNoCheck(ONI_SURPRISE)
sm.lockInGameUI(True, False)
bored_looking_specter = sm.sendNpcController(BORED_LOOKING_SPECTER, 65, -155)
sm.showNpcSpecialActionByObjectId(bored_looking_specter, "summon", 0)
bored_looking_specter2 = sm.sendNpcController(BORED_LOOKING_SPECTER, 110, -155)
sm.showNpcSpecialActionByObjectId(bored_looking_specter2, "summon", 0)
bored_looking_specter3 = sm.sendNpcController(BORED_LOOKING_SPECTER, 150, -155)
sm.showNpcSpecialActionByObjectId(bored_looking_specter3, "summon", 0)
bored_looking_specter4 = sm.sendNpcController(BORED_LOOKING_SPECTER, -550, -155)
sm.showNpcSpecialActionByObjectId(bored_looking_specter4, "summon", 0)
bored_looking_specter5 = sm.sendNpcController(BORED_LOOKING_SPECTER, -400, -155)
sm.showNpcSpecialActionByObjectId(bored_looking_specter5, "summon", 0)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.setSpeakerType(3)
sm.setParam(BOX_CLOSEABLE)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(BORED_LOOKING_SPECTER)
sm.sendNext("#face0#Hey, are you the Human sticking your fleshy nose where it doesn't belong?")
sm.avatarOriented("Effect/OnUserEff.img/emotionBalloon/exclamation3")
sm.sendSay("#face0#Stupid mortal... how arrogant! We'll teach you a lesson!")
sm.blind(True, 255, 0, 0, 0, 500)
sm.sendDelay(500)
sm.sendNpcController(bored_looking_specter, False)
sm.sendNpcController(bored_looking_specter2, False)
sm.sendNpcController(bored_looking_specter3, False)
sm.sendNpcController(bored_looking_specter4, False)
sm.sendNpcController(bored_looking_specter5, False)
sm.blind(True, 255, 0, 0, 0, 0)
sm.sendDelay(1200)
sm.blind(False, 0, 0, 0, 0, 1000)
sm.sendDelay(1400)
sm.lockInGameUI(False, True)
field = chr.getField()
sm.createClock(0, 0, FIGHT_SECONDS)
for i in range(SAMURAI_COUNT):
    pos = field.getRandomPosOnWalkableFoothold(30, False)
    sm.spawnMob(SKELETAL_SAMURAI, pos.getX(), pos.getY())
for i in range(SAMURAI_COUNT):
    sm.waitForMobDeath(SKELETAL_SAMURAI)
sm.sendDelay(AFTER_KILL_DELAY)
sm.warpInstanceOut(RESTING_PLACE, 0)
sm.dispose()
