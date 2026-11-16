# 65950 Gone but Not for Good: to the Hejin Docks
execfile("scripts/quest/_moxuan_story.py")
MO_XUAN = 9401275
DOCKS = 875001001
line(MO_XUAN, "#face5#(Master. Everyone...) ", True, param=BOX_CLOSEABLE)
line(MO_XUAN, "#face5#(I'll be back.) ", param=BOX_CLOSEABLE)
if ask(MO_XUAN, "#face4#(Time to get going.)\r\n\r\n#r(* If you accept, you'll travel to the quest map.)"):
    sm.startQuest(parentID)
    sm.warp(DOCKS)
sm.dispose()
