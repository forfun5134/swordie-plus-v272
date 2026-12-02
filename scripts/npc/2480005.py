execfile("scripts/quest/_johanna_potions.py")

# Characters whose talk was already marked by the old fallback can speak to Johanna again.
for quest in JOHANNA_TALKS:
    if sm.hasQuest(quest) and sm.getQRValueByKey(quest, "clear") != "clear":
        record_johanna_talk(quest)
        break
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
