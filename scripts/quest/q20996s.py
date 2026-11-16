# 20996 [Verne Mine] Digging Deeper - start
execfile("scripts/quest/_verne_mine.py")

line(0, "#fc0xFFbfbfbf#(Von puts on the Black Wings Hat and disappears into the mines.)", True, param=BOX_THOUGHT)
if ask(0, "#fc0xFFbfbfbf#(It's probably best to follow Von into the mines.)", param=BOX_FLIP):
    sm.startQuest(parentID)
    line(0, "#fc0xFFbfbfbf#(It looks like you'll need another Black Wings Hat to enter the mines...)", True, param=BOX_THOUGHT)
sm.dispose()
