# Old Memories : Lost Memory -> Moonlight Bamboo Grove : Crow's Test
FOURTH_MEMORY = 58778
CROW_S_TEST = 800024008
PARAM_2 = 2

if not sm.hasQuestCompleted(FOURTH_MEMORY):
    sm.dispose()
sm.setSpeakerType(8)
sm.setParam(PARAM_2)
if not sm.sendAskYesNo("What is this...?"):
    sm.dispose()
sm.warp(CROW_S_TEST)
sm.dispose()
