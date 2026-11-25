pm = sm.getChr().getPotentialMan()
if pm.getPotentialByKey(1) is None:
    pm.addPotential(pm.startingLine(pm.getActivePreset(), 1))
sm.completeQuestNoRewards(12394)
sm.dispose()
