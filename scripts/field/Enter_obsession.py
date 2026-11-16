# Moonlight Bamboo Grove : Test of Obsession (800024100)
CLEAR_EXP = 5377700
BOX = 37
KAPPA = 9111018
TEST_OF_INSIGHT = 800024002
TEST_OF_OBSESSION = 58772

if sm.hasQuestCompleted(TEST_OF_OBSESSION):
    sm.dispose()
sm.completeQuestNoCheck(TEST_OF_OBSESSION)
sm.showClearStageExpWindow(CLEAR_EXP)
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendNext("#face0#You did it! Although it took you roughly 40 seconds, you managed to discard your obsession. Congratulations.")
sm.lockInGameUI(False, True)
sm.warp(TEST_OF_INSIGHT)
sm.dispose()
