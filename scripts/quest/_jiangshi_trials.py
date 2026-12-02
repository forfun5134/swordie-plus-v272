# The client checks for zero remaining items. Only finish after the character has received the batch.
PORRIDGE_TRIAL = 62144
TALISMAN_TRIAL = 62146
TRIAL_ITEMS = {PORRIDGE_TRIAL: 2270041, TALISMAN_TRIAL: 2270043}
SUPPLIED = "trialSupplied"


def supply_trial(quest):
    if not sm.hasQuest(quest) or sm.getQRValueByKey(quest, SUPPLIED) == "1":
        return
    item = TRIAL_ITEMS[quest]
    # Keep the porridge from Huang Zhen or a partial stack from an earlier attempt.
    missing = 10 - chr.getConsumeInventory().getQuantity(item)
    if missing > 0:
        if not sm.canHold(item, missing):
            sm.chat("Make room in your Use inventory.")
            return
        sm.giveItem(item, missing)
    sm.setQRValue(quest, SUPPLIED, "1")


def finish_trial(quest, exp):
    if sm.getQRValueByKey(quest, SUPPLIED) == "1" and not sm.hasItem(TRIAL_ITEMS[quest]):
        if sm.questEndDialogue(quest):
            from net.swordie.ms.enums import Stat
            sm.giveExp(exp)
            chr.addTraitExp(Stat.willEXP, 15)
