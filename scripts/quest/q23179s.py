# 23179 [Verne Mine] Edelstein, the City of Iron - start
execfile("scripts/quest/_verne_mine.py")

line(FERDI, "#face0#How do you do? My name is Ferdi, and I'm the principal of the school in #bEdelstein#k, the city of iron. We're seeking someone to assist the residents here.", True)
if ask(FERDI, "#face0#If you're interested, I'd appreciate it if you could meet me in Edelstein.\n\n#b#e(If you accept, you will be moved to Edelstein.)"):
    sm.startQuest(parentID)
    sm.warp(EDELSTEIN)
sm.dispose()
