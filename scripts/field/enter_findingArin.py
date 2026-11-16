# Forest of Peace : Omen's Call (302040500)
OMEN = 8230047
OMEN_SPOTS = (
    (-800, 185), (-600, 185), (-488, 185), (-400, 185), (-300, 185), (-200, 185), (0, 185), (50, 185), (100, 185),
    (-743, -295), (-643, -295), (-286, -235), (-200, -235), (387, -295), (200, -235),
)
ARIN_ABOUT = 32644

if sm.hasQuest(ARIN_ABOUT) and not sm.isComplete(ARIN_ABOUT) and not sm.hasMobsInField():
    sm.systemMessage("Eliminate all Omens and rescue Arin.")
    for x, y in OMEN_SPOTS:
        sm.spawnMob(OMEN, x, y, False)
sm.dispose()
