# Recover the notebook for characters who used the old rewardless Curious Ghost fallback.
if (sm.getFieldID() == 410000870 and sm.hasQuest(39940)
        and (sm.hasQuest(39941) or sm.hasQuestCompleted(39941)) and not sm.hasItem(4037174)):
    if sm.canHold(4037174, 1):
        if sm.hasQuestCompleted(39941) or sm.completeQuest(39941):
            sm.giveItem(4037174)
    else:
        sm.chat("Make room in your Etc inventory.")
