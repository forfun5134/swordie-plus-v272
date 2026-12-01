# Querencia Town Square, portal goCafe (a hidden portal, type 8, by Kenneth's House up top): Amy's First Cafe
# (871000003), at its goPlaza portal (map data: the cafe's goPlaza leads back to the square). The cafe is Kenneth's
# guest house from [Home] Amy's First Cafe (65435) on ("Now she's asked Kenneth for permission to convert his guest
# house into a cafe"); before that (inferred) the door doesn't open.
if sm.hasQuestCompleted(65435):
    sm.warp(871000003, 1)
else:
    sm.chat("The door is locked.")
sm.dispose()
