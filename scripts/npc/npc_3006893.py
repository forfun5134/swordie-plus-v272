# Altar of Eternity (3006893) - [Tallahart] The Covenant (36792): "Prague asks you to bring him items hidden at various altars in the
# city. Investigate each altar." The hand-in wants Idun's Apple, the Ring of Eternal Life and the Phantom Compass, and
# the city has three altars (Map.wz). The Ring goes with the Altar of Eternity by name; the other two are matched in
# ID order (inferred).
THE_COVENANT = 36792
ITEM = 4037386  # Ring of Eternal Life

if sm.hasQuest(THE_COVENANT) and not sm.hasItem(ITEM):
    if sm.canHold(ITEM, 1):
        sm.giveItem(ITEM)
    else:
        sm.chat("Make room in your Etc inventory.")
sm.dispose()
