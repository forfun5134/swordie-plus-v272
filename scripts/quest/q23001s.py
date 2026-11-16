# 23001 Request from a Kindergarten Teacher - start
execfile("scripts/quest/_edelstein_resistance.py")

line(ELEX, "#face2##b(The man yawns widely, before noticing you and scowling.)#k\r\nYou're #h0#, right? I've heard about you. What do you want?", True)
line(ELEX, "#face2#Eh? The headmaster sent you to help the townspeople? Yeah, I'll take you up on that offer. I have plenty of work.")
line(ELEX, "#face2#Shouldn't be too tough. I want to plant a garden here, to make the place more kid-friendly and the like. ")
if confirm(ELEX, ELEX_NPC, "#face2#Grab me some #b#t4000595#s#k to plant in the garden. Got it?"):
    line(ELEX, "#face2#Shouldn't be too hard to find. Just exit west out of town, hunt some #r#o0150000# enemies#k, and grab the #t4000595#s they drop. Get me #b5#k. That should be enough to start a garden.", True)
    begin(parentID)
sm.dispose()
