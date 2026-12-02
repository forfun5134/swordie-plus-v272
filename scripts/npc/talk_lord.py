# Lohd (2132001), Desolate Land.
MEDICINE = 4036861

if sm.hasQuest(36350) and sm.hasQuestCompleted(36349):
    if sm.getQRValue(36350, "lord") != "talk" or sm.hasItem(MEDICINE):
        sm.chat("You told Lohd about the baby. Report back to Sion.")
        if sm.hasItem(MEDICINE):
            sm.consumeItem(MEDICINE)
        sm.setQRValue(36350, "lord", "talk")
elif sm.hasQuest(36348) and sm.hasQuestCompleted(36349) and not sm.hasItem(MEDICINE):
    # Recover medicine for characters who finished the old rewardless turn-in.
    if sm.canHold(MEDICINE, 1):
        sm.giveItem(MEDICINE)
    else:
        sm.sendSayOkay("Make room in your Etc inventory for the medicine.")
