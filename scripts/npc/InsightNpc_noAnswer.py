# Moonlight Bamboo Grove : Test of Insight, a wrong pick
KAPPA = 9111018
PARAM_5 = 5
TEST_OF_INSIGHT = 800024002

sm.setSpeakerType(4)
sm.setSpeakerID(parentID)
sm.setParam(PARAM_5)
sm.setInnerOverrideSpeakerTemplateID(KAPPA)
sm.sendNext("Aww, that's a cute guess. BUT IT'S WRONG! \r\nFocus your mind, and try again!")
sm.warp(TEST_OF_INSIGHT)
sm.dispose()
