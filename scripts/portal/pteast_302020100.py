# Ellin Forest : Fairy Queen's Nest (302020100), east: Encounter with Arin 1 the first time
ARIN_RECORD = 32628
ENCOUNTER_WITH_ARIN_1 = 302090200
OCCUPIED_ELLIN_FOREST_3 = 302020400

if sm.getQuestEx(ARIN_RECORD, "arin") != "1":
    sm.warp(ENCOUNTER_WITH_ARIN_1, 0)
else:
    sm.warp(OCCUPIED_ELLIN_FOREST_3, 1)
sm.dispose()
