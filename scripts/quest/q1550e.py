# 1550 [Lion King's Castle] Among the Tundra - end
execfile("scripts/quest/_lion_castle.py")

line(LION_CASTLE_J, "The Alliance send you? ", True)
sm.completeQuest(parentID)
line(LION_CASTLE_J, "Glad you made it. I'm J from the Resistance, and I'm looking into the Lion King's Castle, but you already knew that.")
sm.dispose()
