# 23112 Surl's Request 1 - start
execfile("scripts/quest/_edelstein_resistance.py")

if accept(SURL, SURL, "#face0#Oh, jeepers. I have no time to rest. I want to take a 'nap' but I can't because of the 'roaches.' Why don't you lend this old man a hand?"):
    line(SURL, "#face0#I know that girl who hangs out #b'underground' will know how to get rid of the 'roaches'#k. Go talk to her and ask for advice.", True, BOX)
    begin(parentID)
sm.dispose()
