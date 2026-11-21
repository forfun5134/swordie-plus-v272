# 36735 West Sanctum Patrol - start. The quest says "Talk to Eskalade" about the West Sanctum, and Cartalion's hand-in
# needs record dir=end (Check.img), but no map places Eskalade (3000018) and the start script was missing, so nothing
# ever set it and the Angelic Buster chain stopped here (36736 Sacred Stone Reclamation needs this one). Eskalade plays
# the quest's official lines; accepting records the talk, and the next step is telling Cartalion (3000000) in Pantheon.
ESKALADE = 3000018
WEST_SANCTUM_PATROL = 36735

if sm.questStartDialogue(parentID, ESKALADE):
    sm.setQuestEx(WEST_SANCTUM_PATROL, "dir", "end")
sm.dispose()
