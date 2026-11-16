# Soul fragments: ten FRAGMENT items make one of souls at random.

rand = sm.getRandomIntBelow(len(souls))
if not sm.hasItem(FRAGMENT, 10):
    sm.sendSayOkay("You need at least 10 soul fragments to create a soul.")
elif chr.getConsumeInventory().isFull():
    sm.sendSayOkay("Please make some space in your USE inventory before using this.")
else:
    soul = souls[rand]
    sm.consumeItem(FRAGMENT, 10)
    sm.giveItem(soul)
