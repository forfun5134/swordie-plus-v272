# Ellin Forest : Fairy Queen's Nest (302020100), west: Encounter with Arin 2 during Evidence in Ellin Forest
EVIDENCE_IN_ELLIN_FOREST = 32635
ENCOUNTER_WITH_ARIN_2 = 302090210
WAY_TO_THE_FAIRY_QUEEN = 302020000

if sm.hasQuest(EVIDENCE_IN_ELLIN_FOREST) and not sm.isComplete(EVIDENCE_IN_ELLIN_FOREST):
    sm.warp(ENCOUNTER_WITH_ARIN_2, 0)
else:
    sm.warp(WAY_TO_THE_FAIRY_QUEEN, 1)
sm.dispose()
