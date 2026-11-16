# Moonlight Bamboo Grove : Test of Insight (800024002)
TEST_OF_INSIGHT = 58773
BOX = 37
KAPPA = 9111018
YOROZU = 9112015
PARAM_4 = 4
TEST_OF_INSIGHT_STAGE_1 = 800024200

sm.setQuestEx(TEST_OF_INSIGHT, "stage", "0")
sm.lockInGameUI(False, True)
sm.lockInGameUI(False, True)
sm.lockInGameUI(True, False)
sm.setSpeakerType(3)
sm.setParam(BOX)
sm.setColor(1)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendNext("#face0#The second part of the test determines whether you possess keen eyes and insight.")
sm.sendSay("#face0#Here, Sir, you will encounter facsimiles of individuals you know. You must find the ones that stand out as unusual.")
sm.sendSay("#face0#Let me know when you've picked one.")
sm.lockInGameUI(False, True)
sm.setSpeakerType(4)
sm.setSpeakerID(YOROZU)
sm.setParam(PARAM_4)
sm.setColor(0)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
if not sm.sendAskYesNo("Are you ready?"):
    sm.dispose()
sm.warp(TEST_OF_INSIGHT_STAGE_1)
sm.dispose()
