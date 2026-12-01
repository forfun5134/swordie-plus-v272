# The Special Ink (36937, Aran), end - Jin Jin (2091008). He makes the ink from the materials (Check.img: 5 each of
# 4000588, 4000589, 4000590). Act.img has no items for this quest, so they are exchanged here: the materials for
# 8 Special Ink (4037300, the ink The Black Scroll 36936 needs; QuestInfo's reward is 8 Special Ink).
INK, COUNT = 4037300, 8
MATERIALS = (4000588, 4000589, 4000590)
if sm.hasQuest(parentID):
    if not sm.canHold(INK, COUNT):
        sm.setSpeakerID(2091008)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questEndDialogue(parentID, 2091008):
        for item in MATERIALS:
            sm.consumeItem(item, 5)
        sm.giveItem(INK, COUNT)
    else:
        sm.questStopDialogue(parentID, 1, 2091008)
sm.dispose()
