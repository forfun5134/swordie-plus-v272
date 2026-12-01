# The bush (tree_n), East Tower Bell.
if sm.getFieldID() == 811000014 and sm.hasQuest(58914) and not sm.hasItem(4034131):
    if sm.canHold(4034131, 1):
        sm.giveItem(4034131)
    else:
        sm.chat("Make room in your Etc inventory.")
