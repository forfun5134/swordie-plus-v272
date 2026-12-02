# More Investigating. Act has no item deduction or EXP for this scripted hand-in.
if sm.questEndDialogue(parentID):
    sm.consumeItem(4037288)
    sm.giveExp(515107)
    sm.setQRValue(23191, "quest", "1")
