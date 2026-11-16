# 12396 The Eye Opener - start: the client asks for it at level 50; all three Inner Ability lines, no talk

pm = chr.getPotentialMan()
for line in (1, 2, 3):
    if pm.getPotentialByKey(line) is None:
        pm.addPotential(pm.generateRandomPotential(line))
sm.completeQuestNoCheck(parentID)
sm.dispose()
