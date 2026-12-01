def finish_ellin_quest(sm, chr, quest_id, exp, take=(), give=None):
    if not sm.isComplete(quest_id) or not chr.getQuestManager().meetsCompleteRequirements(quest_id):
        return False
    for item_id, quantity in take:
        if not sm.hasItem(item_id, quantity):
            sm.sendSayOkay("You still need #b#z%d##k." % item_id)
            return False
    if give is not None and not sm.canHold(give, 1):
        sm.sendSayOkay("Make room in your Etc inventory for the quest item.")
        return False
    if not sm.completeQuest(quest_id):
        return False

    for item_id, quantity in take:
        sm.consumeItem(item_id, quantity)
    if give is not None:
        sm.giveItem(give)
    sm.giveExp(exp)
    return True
