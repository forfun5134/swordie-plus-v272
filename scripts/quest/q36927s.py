# The Black Wings' Conspiracy (36927, Aran), start - Tru (1002104). He sends the coded Puppeteer's Document (4037306) to
# Lilin; the quest is handed in with it (Check.img) and Act.img gives nothing, so it came from this script.
ITEM = 4037306
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ITEM):
        sm.setSpeakerID(1002104)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questStartDialogue(parentID, 1002104) and not sm.hasItem(ITEM):
        sm.giveItem(ITEM)
sm.dispose()
