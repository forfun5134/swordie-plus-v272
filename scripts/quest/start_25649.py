# Guwaru's Mark has no Quest.wz start script. The normal quest accept hook opens the encounter.
if sm.hasQuest(25649):
    sm.setNextInstanceProperty("guwaruEncounter", True)
    sm.warpInstanceIn(930020000, 0)
