# 20995 [Verne Mine] In the Back of My Mine - start
execfile("scripts/quest/_verne_mine.py")

line(0, "#fc0xFFbfbfbf#(I've delivered Gabrielle's Letter.)", True, param=BOX_THOUGHT)
line(0, "#fc0xFFbfbfbf#(Is Gabrielle really all right? I can't help but worry about her...)", param=BOX_THOUGHT)
if ask(0, "#fc0xFFbfbfbf#(I should go back into the mine and check on her.)", param=BOX_FLIP):
    sm.startQuest(parentID)
sm.dispose()
