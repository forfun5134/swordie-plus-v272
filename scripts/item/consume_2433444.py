# Legendary Cryptic Chest
MAPLE_ADMINISTRATOR = 9010000
MIN_LEVEL = 100
BOX_DAYS = 7
FROZEN_WEAPON_BOX = 2433509
FROZEN_SECONDARY_WEAPON_BOX = 2433510
FROZEN_HAT = 1004404
FROZEN_CAPE = 1102799
FROZEN_SUIT = 1052893

sm.setSpeakerType(4)
sm.setSpeakerID(MAPLE_ADMINISTRATOR)
if chr.getLevel() < MIN_LEVEL:
    sm.sendSayOkay("This box is only available for characters #e#bLv. 100#n#k or higher. It's been said it contains very powerful equipment, so good luck.")
elif sm.giveBoxItems([FROZEN_WEAPON_BOX, FROZEN_SECONDARY_WEAPON_BOX, FROZEN_HAT, FROZEN_CAPE, FROZEN_SUIT], BOX_DAYS):
    chr.consumeItem(parentID, 1, False)
    sm.sendSayOkay("You got your gifts! Be sure to check their durations before you use them.")
else:
    sm.sendSayOkay("You don't have enough space in your inventory to receive the reward.")
