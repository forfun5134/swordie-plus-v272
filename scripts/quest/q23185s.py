# 23185 [Verne Mine] Geared Up and Ready to Go - start
execfile("scripts/quest/_verne_mine.py")

line(VON, "#face0#Shh! Lower your voice! You don't want the gatekeepers finding out we've come to rescue #p2154004#, do you?", True)
line(VON, "#face0##p2154004# is just beyond that gate, but we can't enter because of those gatekeepers... Ugh, this is so frustrating.")
line(VON, "#face0#How can we get past them? The Rock Shield worked, but the gatekeeper was too strong. That darn rabbit!")
line(VON, "#face0#I haven't given up yet though! I will enter the mine somehow and rescue poor #p2154004#!")
if ask(VON, "#face0#I've already devised a new plan. You'll join me, right?"):
    sm.startQuest(parentID)
    line(VON, "#face0#According to rumors, someone around here sells #b#t1003134#s#k. If we wear them, the Black Wings will let us in.", True)
    line(VON, "#face0#So please go get a #t1003134#. I'm counting on you, friend!")
sm.dispose()
