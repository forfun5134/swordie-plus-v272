# Unwavering Darkness. Perzen gives a scroll and opens Guwaru's Mark.
SCROLL = 2430884

if not sm.hasItem(SCROLL) and not sm.canHold(SCROLL, 1):
    sm.chat("Make room in your Use inventory.")
elif sm.questStartDialogue(parentID) and sm.completeQuest(parentID):
    if not sm.hasItem(SCROLL):
        sm.giveItem(SCROLL)
    sm.setQRValue(25648, "not", "1")
