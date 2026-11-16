# Ellin Forest : Rescue Girl (302020600)
OMEN = 8230047
OMEN_SPOTS = ((-570, 90), (-900, 90), (-1100, 90))
EVIDENCE_IN_ELLIN_FOREST = 32635

if sm.hasQuest(EVIDENCE_IN_ELLIN_FOREST) and not sm.isComplete(EVIDENCE_IN_ELLIN_FOREST) and not sm.hasMobsInField():
    for x, y in OMEN_SPOTS:
        sm.spawnMob(OMEN, x, y, False)
sm.dispose()
