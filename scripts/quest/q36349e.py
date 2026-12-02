# Need Fever Medicine. Lohd gives the medicine and sends the player back to Sion.
execfile("scripts/quest/_ellin_forest.py")
if finish_ellin_quest(sm, chr, parentID, 213188, give=4036861):
    sm.warp(300000002)
