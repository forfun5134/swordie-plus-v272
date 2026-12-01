# The Shadow Knight's Letter (36938, Aran), start - Mr. Do (2090004). He "wants you to bring" the restored scroll to Mu
# Gong: the Picture Scroll (4037322), which the quest is handed in with (Check.img) and nothing else gives.
ITEM = 4037322
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ITEM):
        sm.setSpeakerID(2090004)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questStartDialogue(parentID, 2090004) and not sm.hasItem(ITEM):
        sm.giveItem(ITEM)
sm.dispose()
