# Housewarming Gift (Item.wz spec: script consume_2630702, npc 9010000), from [Home] A Caretaker's Duties: four
# furnishings, the versions that "cannot be added to your collection". Four GMS openings (2026-11-22: cozy + Alvin,
# antique + Amy, eco-friendly + Amy, and the MapleStory Wiki's list) always give the Red Iron Mini Safe, then one
# sectional piece, one small decoration and one poster that differ between them, so each is picked at random. The five
# posters seen (My Empress, Into Arcana, Stellar Detectives, Knights In Action, Dreamweaver) are all from the run of 12
# non-collection posters (2671020-2671031), so it picks from all of them.
import random
GIFT = 2630702
SAFE = 2672003
SECTIONALS = [2672019, 2672020]  # Cream Fabric Sectional Endcap, Mid Piece
DECORATIONS = [2672025, 2672026, 2672027]  # Orange Mushroom Plush, Small Clay Wildflower Pot, Sunflower Pot
POSTERS = list(range(2671020, 2671032))  # Dragon Master ... Battlefield Idol Poster
USE = 2  # inventory type

contents = [SAFE, random.choice(SECTIONALS), random.choice(DECORATIONS), random.choice(POSTERS)]
if sm.getEmptyInventorySlots(USE) < len(contents):
    sm.chat("You need %d free slots in your Use inventory." % len(contents))
else:
    sm.consumeItem(GIFT)
    for item in contents:
        sm.giveItem(item, 1)
sm.dispose()
