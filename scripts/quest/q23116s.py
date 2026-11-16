# 23116 The New Ally - start: the Secret Plaza scene (931000461) completes it
execfile("scripts/quest/_edelstein_resistance.py")

SOMEWHERE_IN_SECRET_PLAZA = 931000461

if accept(VITA, VITA_RESISTANCE, "#face10#But I'm feeling much better now. I want to go tell everyone that I'm better now. #h0#, would you like to come with me?", BOX_CLOSEABLE):
    sm.warp(SOMEWHERE_IN_SECRET_PLAZA)
sm.dispose()
