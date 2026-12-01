execfile("scripts/quest/_jiangshi_trials.py")

if sm.getFieldID() == 701100000:
    for quest in (PORRIDGE_TRIAL, TALISMAN_TRIAL):
        if sm.hasQuest(quest) and sm.getQRValueByKey(quest, SUPPLIED) != "1":
            supply_trial(quest)
            break
    else:
        line = sm.getRandomNpcDefaultLine(parentID)
        if line is not None:
            sm.sendSayOkay(line)
