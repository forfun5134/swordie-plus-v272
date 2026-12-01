# Curious Ghost, the subquest for Lost Notebook.
NOTEBOOK = 4037174

if sm.getFieldID() == 410000870 and sm.hasQuest(39940) and not sm.hasItem(NOTEBOOK):
    if not sm.canHold(NOTEBOOK, 1):
        sm.chat("Make room in your Etc inventory.")
    elif sm.questStartDialogue(39941):
        if sm.hasQuest(39940) and not sm.hasItem(NOTEBOOK):
            if not sm.canHold(NOTEBOOK, 1):
                sm.chat("Make room in your Etc inventory.")
            elif sm.completeQuest(39941):
                sm.giveItem(NOTEBOOK)
