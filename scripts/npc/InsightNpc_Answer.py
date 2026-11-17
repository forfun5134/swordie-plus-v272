# Moonlight Bamboo Grove : Test of Insight, the one that stands out
KAPPA = 9111018
PARAM_5 = 5
TEST_OF_INSIGHT = 58773
TEST_OF_ANGUISH = 800024003

STAGES = {
    800024200: (1, "Excellent! Wasn't that simple?", 800024220),
    800024220: (2, "Looks like you've got the hang of telling when something's not right.\r\nRemember that feeling.", 800024240),
    800024240: (3, "Wow! You have keen eyes.", 800024260),
    800024260: (4, "Wow! Just one more.", 800024280),
    800024280: (5, "Excellent. Good work.", TEST_OF_ANGUISH),
}

row = STAGES.get(sm.getFieldID())
if row is not None:
    stage, line, nextField = row
    sm.setQuestEx(TEST_OF_INSIGHT, "stage", str(stage))
    sm.setSpeakerType(4)
    sm.setSpeakerID(parentID)
    sm.setParam(PARAM_5)
    sm.setInnerOverrideSpeakerTemplateID(KAPPA)
    sm.sendNext(line)
    sm.warp(nextField)
sm.dispose()
