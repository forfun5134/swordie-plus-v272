# Quest 62139 (the Pale Jiangshi rope quest), start - 9310535. He "handed you a Special Jiangshi Log Rope" (QuestInfo): 2270042
# (Item.wz 0227.img: mob 9600315 Pale Jiangshi, creates the Logged Jiangshi 4034706 the quest is handed in with).
# Act.img gives nothing, so the rope came from this script.
ROPE = 2270042
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ROPE):
        sm.setSpeakerID(9310535)
        sm.sendSayOkay("Please make some room in your Use inventory first.")
    elif sm.questStartDialogue(parentID, 9310535) and not sm.hasItem(ROPE):
        sm.giveItem(ROPE)
sm.dispose()
