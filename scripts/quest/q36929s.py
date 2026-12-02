# Seal Stone of Victoria Island (36929, Aran), start - Tru (1002104). "I'd better deliver the Seal Stone to Lilin": Tru
# hands over the Seal Stone of Victoria Island (4037298), which the quest is handed in with and nothing else gives.
ITEM = 4037298
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ITEM):
        sm.setSpeakerID(1002104)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questStartDialogue(parentID, 1002104) and not sm.hasItem(ITEM):
        sm.giveItem(ITEM)
sm.dispose()
