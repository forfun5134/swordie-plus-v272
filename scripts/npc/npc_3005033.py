# Kelly's Letter, Renovated Garage.
if sm.getFieldID() == 410003080 and sm.hasQuest(38133) and not sm.hasItem(4037172):
    if sm.canHold(4037172, 1):
        sm.giveItem(4037172)
    else:
        sm.chat("Make room in your Etc inventory.")
