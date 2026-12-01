# Scorched Scripture, Find Magne's Stuff.
ITEM = 4037489

if sm.getFieldID() == 410001057 and sm.hasQuest(39946) and not sm.hasItem(ITEM):
    if sm.canHold(ITEM, 1):
        sm.giveItem(ITEM)
    else:
        sm.chat("Make room in your Etc inventory.")
