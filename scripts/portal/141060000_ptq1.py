# 141060000 - anchor at Nora's Cove while Nerd Rescue is running
if sm.hasQuest(32170):
    DESTINATION = 141010400
    DESTINATION_PORTAL = 0
    ANCHOR_QUESTION = "You sure you want to anchor up here? That place looks nastier than a hermit crab's belly."
    INSTANCE = True
    execfile("scripts/portal/riena_anchor.py")
