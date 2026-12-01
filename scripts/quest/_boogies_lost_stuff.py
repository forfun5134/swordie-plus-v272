# The Agony of 10 Boogies and its three exchanges in Edelstein.
AGONY = 36480
BELONGINGS = {
    36481: (4036864, 2291),
    36482: (4036865, 2291),
    36483: (4036866, 2673),
}


def finish_boogies_errand(quest):
    if not sm.hasQuest(AGONY):
        return
    item, exp = BELONGINGS[quest]
    if not sm.hasItem(item) and not sm.canHold(item, 1):
        sm.chat("Make room in your Etc inventory.")
        return
    if sm.questStartDialogue(quest) and sm.completeQuest(quest):
        if not sm.hasItem(item):
            sm.giveItem(item)
        sm.giveExp(exp)


def resume_boogies_errand(quest):
    if not sm.hasQuest(AGONY):
        return False
    if sm.hasQuest(quest):
        finish_boogies_errand(quest)
        return True
    item, _ = BELONGINGS[quest]
    if not sm.hasQuestCompleted(quest) or sm.hasItem(item):
        return False
    if sm.canHold(item, 1):
        sm.giveItem(item)
    else:
        sm.chat("Make room in your Etc inventory.")
    return True
