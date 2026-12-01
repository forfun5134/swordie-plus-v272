# 3472 - The Way to Papulatus (Flo, 2041023): the repeatable stand-in for the Piece of Cracked Dimension.
# Quest.wz has endscript q3472e and an empty Act, so the script hands it over; its line is Flo's from 3471's Say/1,
# where [Papulatus] The Way to Papulatus gives the same piece (Act/1 item 4031179).
PIECE = 4031179

if not sm.canHold(PIECE):
    sm.chat("Please make room in your Etc. inventory.")
else:
    sm.sendNext("Here's the #b#t4031179:##k. Use it to close up the Dimensional Crack that #o8500002# is hiding in. Trust me, that'll get his attention.")
    sm.giveItem(PIECE)
    sm.completeQuest(parentID)
sm.dispose()
