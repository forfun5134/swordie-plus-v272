# A mount coupon whose mount skill the script names: mount (the skill) and MOUNT (its name in the chat lines).

if sm.hasSkill(mount):
    sm.chat("You already have the '" + MOUNT + "' mount.")
else:
    sm.consumeItem()
    sm.giveSkill(mount)
    sm.chat("Successfully added the '" + MOUNT + "' mount.")
