# Big Mushroom (2131012), Mushroom Hill Entrance.
MUSHROOM = 4036857

if sm.hasQuest(36352) and not sm.hasItem(MUSHROOM):
    if sm.canHold(MUSHROOM, 1):
        sm.giveItem(MUSHROOM)
    else:
        sm.sendSayOkay("Make room in your Etc inventory for the mushroom.")
