# Zarak's Box. GMS's reward pool is documented, but the weights are unknown.
SPELL_TRACE = 4001832
HUNTERS_LUCK = 2450000
EPIC_POTENTIAL_SCROLL = 2049705
ONE_WEEK_HOURS = 7 * 24

if sm.hasItem(parentID):
    if not all(sm.canHold(item_id, quantity) for item_id, quantity in
               ((SPELL_TRACE, 50), (HUNTERS_LUCK, 1), (EPIC_POTENTIAL_SCROLL, 1))):
        sm.sendSayOkay("Make room in your Use and Etc inventories before opening the box.")
    else:
        roll = sm.getRandomIntBelow(100)
        sm.consumeItem()
        if roll < 5:
            sm.giveItemWithExpiry(HUNTERS_LUCK, ONE_WEEK_HOURS)
        elif roll < 10:
            sm.giveItemWithExpiry(EPIC_POTENTIAL_SCROLL, ONE_WEEK_HOURS)
        else:
            sm.giveItem(SPELL_TRACE, 30 if roll < 55 else 50)
