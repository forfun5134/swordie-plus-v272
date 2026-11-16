# 23188 [Verne Mine] I Can't Escape - start
execfile("scripts/quest/_verne_mine.py")

if ask(0, "#fc0xFFbfbfbf#(I should see if Gabrielle and Von escaped safely.)", param=BOX_FLIP):
    sm.startQuest(parentID)
sm.dispose()
