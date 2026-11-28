pm = sm.getChr().getPotentialMan()
if pm.getPotentialByKey(2) is None:
    pm.addPotential(pm.startingLine(pm.getActivePreset(), 2))
sm.completeQuestNoRewards(12395)
sm.dispose()
