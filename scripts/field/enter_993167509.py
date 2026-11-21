# Tyrant's Throne (993167509), after Magnus is beaten in 993167670: he escapes with the Outrigger; back to Edea
execfile("scripts/quest/_heliseum_nova.py")

MAGNUS = 3001129
THE_FINAL_BATTLE = 38858

if chr.getInstance() is not None and sm.hasQuest(THE_FINAL_BATTLE):
    scene(MAGNUS, BOX, "#face0#Y-you... How did you...?!")
    scene(MAGNUS, BOX, "#face0#N-no. This isn't the end. It can't be. I have so much more to do!")
    scene(MAGNUS, BOX, "#face0#I...! ")
    scene(MAGNUS, BOX, "#face0#This is...? ")
    scene(0, BOX_FLIP, "Where's the Holy Relic? Did Magnus take it?")
    scene(0, BOX_FLIP, "Crud. What am I supposed to now?")
    scene(0, BOX_FLIP, "...I better tell Edea what happened.")
    sm.warpInstanceOut(DOWNTOWN_BLACK_MARKET, 0)
sm.dispose()
