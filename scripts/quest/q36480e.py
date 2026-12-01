# The Agony of 10 Boogies. Check.wz requires all three belongings; Act.wz leaves the hand-in to the script.
if sm.questEndDialogue(parentID):
    sm.consumeItem(4036864, 1)
    sm.consumeItem(4036865, 1)
    sm.consumeItem(4036866, 1)
    sm.giveExp(2291)
