# Moonlight Bamboo Grove : Test of Anguish (800024300)
TEST_OF_ANGUISH = 58774
BOX = 37
KAPPA = 9111018
MANIFESTATION_OF_ANGUISH = 9400060
CLEAR_EXP = 5377700
LOST_MEMORY = 800024004

if sm.hasQuestCompleted(TEST_OF_ANGUISH):
    sm.dispose()
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendNext("#face0#This is the third part of the test. The most important thing in the pursuit of enlightenment is to purge your mental anguish! This test will determine whether you're capable of that.")
sm.lockInGameUI(False, True)
field = chr.getField()
pos = field.getRandomPosOnWalkableFoothold(30, False)
sm.spawnMob(MANIFESTATION_OF_ANGUISH, pos.getX(), pos.getY())
sm.waitForMobDeath(MANIFESTATION_OF_ANGUISH)
sm.completeQuestNoCheck(TEST_OF_ANGUISH)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.playSound("Party1/Clear", 100)
sm.warpInstanceOut(LOST_MEMORY, 0)
sm.dispose()
