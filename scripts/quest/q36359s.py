# Ellin's Choice. Ellin gives the letter for Athena Pierce.
LETTER = 4036858

if sm.hasItem(LETTER) or sm.canHold(LETTER, 1):
    if sm.questStartDialogue(parentID) and not sm.hasItem(LETTER):
        sm.giveItem(LETTER)
else:
    sm.sendSayOkay("Make room in your Etc inventory for the letter.")
