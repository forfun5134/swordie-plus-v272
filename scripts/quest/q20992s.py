# 20992 [Verne Mine] Nothing Happened - start
execfile("scripts/quest/_verne_mine.py")

line(BUCK_TEETH, "#face0#What? It's the same as always! You must have misjudged the Guard Robot's path. Stupid human. I guess not all humans are smart.", True)
line(BUCK_TEETH, "#face0#Never mind that! I have to worry about my mission. My mission is to keep my eyes on #p2154004#. It's not like she can escape, but a job's a job.")
line(BUCK_TEETH, "#face0#Speaking of, leave me to it and go fix up the busted #rGuard Robots#k.")
if ask(BUCK_TEETH, "#face0#How? Smash them to bits, of course. Did you forget that the Guard Robots manufacturing is automatic? We've got the things coming out our ears, honestly. Scrap at least #r50#k of them."):
    sm.startQuest(parentID)
    line(BUCK_TEETH, "#face0#Good, #bWatchman Kwan#k over there will take care of it. Don't sleep on the job!", True)
sm.dispose()
