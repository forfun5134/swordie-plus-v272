# Flower Bloomed in Mushroom Hill (2131013), Mushroom Hillside.
FLOWER = 4036854

if sm.hasQuest(36347) or sm.hasQuest(36351):
    needed = 3 - sm.getQuantityOfItem(FLOWER)
    if needed > 0:
        if sm.canHold(FLOWER, needed):
            sm.giveItem(FLOWER, needed)
        else:
            sm.sendSayOkay("Make room in your Etc inventory for the flowers.")
