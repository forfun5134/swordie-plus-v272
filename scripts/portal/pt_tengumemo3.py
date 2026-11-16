# Old Memories : Lost Memory -> Old Memories : Third Memory
THIRD_MEMORY = 800024440
PARAM_2 = 2

sm.lockInGameUI(False, True)
sm.setSpeakerType(8)
sm.setParam(PARAM_2)
if not sm.sendAskYesNo("What is this...?"):
    sm.dispose()
sm.warp(THIRD_MEMORY)
sm.dispose()
