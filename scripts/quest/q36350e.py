# Desolate Land.
execfile("scripts/quest/_ellin_forest.py")
if sm.hasQuest(parentID) and sm.hasItem(4036861):
    sm.sendSayOkay("Please return the medicine to Lohd in Desolate Land first.")
else:
    finish_ellin_quest(sm, chr, parentID, 213188)
