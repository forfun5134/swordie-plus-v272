# A Piece of Past. Finish the conversation and return from Queensheart Forest to Altaire Camp.
if sm.questStartDialogue(parentID) and sm.completeQuest(parentID):
    if sm.hasItem(2430884):
        sm.consumeItem(2430884, 1)
    sm.warp(300000000, 0)
