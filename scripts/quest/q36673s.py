# Special Mission (36673), start - Rasha (3006213). The mission is to capture 10 Menacing Outlaws (8645355) alive with
# "the rope Rasha gave you" (QuestInfo): the Rope (2270064, Item.wz 0227.img: mob 8645355, creates the Captured Enemy
# 4037081 the quest is handed in with). Act.img gives nothing, so the rope came from this script; one per capture, as
# the capture quests that do list their cages give (23653: 5 cages for 5 beasts).
ROPE, COUNT = 2270064, 10
if not sm.hasQuest(parentID) and not sm.hasQuestCompleted(parentID):
    if not sm.canHold(ROPE, COUNT):
        sm.setSpeakerID(3006213)
        sm.sendSayOkay("Please make some room in your Use inventory first.")
    elif sm.questStartDialogue(parentID, 3006213) and not sm.hasItem(ROPE):
        sm.giveItem(ROPE, COUNT)
sm.dispose()
