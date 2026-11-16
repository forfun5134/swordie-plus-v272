# Old Memories : Third Memory -> Old Memories : Fourth Memory
FOURTH_MEMORY = 800024460
PARAM_2 = 2

sm.setSpeakerType(8)
sm.setParam(PARAM_2)
sm.setColor(0)
if not sm.sendAskYesNo("I should collect cucumbers for the rite."):
    sm.dispose()
sm.warp(FOURTH_MEMORY)
sm.dispose()
