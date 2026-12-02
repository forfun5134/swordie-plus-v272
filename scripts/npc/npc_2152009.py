execfile("scripts/quest/_boogies_lost_stuff.py")

# Ulrika can send a player back to the hideout if they leave before getting the cream.
if not resume_boogies_errand(36483) and sm.hasQuest(23928) and not sm.hasItem(4032760):
    if sm.sendNext("#L0#Enter Ulrika's Hideout.#l") == 0:
        sm.warp(931010020)
