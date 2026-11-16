# 23122 Abuses of the Black Wings - start
execfile("scripts/quest/_edelstein_resistance.py")

line(0, "It looks like the thieves dropped something...", True, BOX_THOUGHT)
line(0, "A #t4032745#...\r\nWhy would the thieves have this? Are they working with the Black Wings...?", param=BOX_THOUGHT)
speak(0, BOX_FLIP)
if sm.sendAskAccept2("#fc0xFFbfbfbf#(This doesn't seem like something you should keep to yourself. You should tell #p2151003#.)"):
    begin(parentID)
    line(0, "#fc0xFFbfbfbf#(You should go talk to #b#p2151003##k#fc0xFFbfbfbf# at the #bUnderground Base#k#fc0xFFbfbfbf#.)", True, BOX_THOUGHT)
sm.dispose()
