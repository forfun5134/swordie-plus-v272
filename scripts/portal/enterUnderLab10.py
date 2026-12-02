# The left portal at the Entrance to Gelimer's Lab.
DIARY = 4037288

if sm.getFieldID() == 931000640 and sm.hasQuest(23193):
    if not sm.hasItem(DIARY):
        if sm.canHold(DIARY, 1):
            sm.giveItem(DIARY)
        else:
            sm.chat("Make room in your Etc inventory.")
    if sm.hasItem(DIARY) and sm.getQRValueByKey(23193, "quest") != "1":
        sm.setQRValue(23193, "quest", "1")
        sm.chat("You found Gelimer's Research Diary and overheard him talking to Orchid.")
