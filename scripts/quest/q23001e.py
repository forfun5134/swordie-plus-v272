# 23001 Request from a Kindergarten Teacher - end
execfile("scripts/quest/_edelstein_resistance.py")

line(ELEX, "#face2#You got the #t4000595#s, I see. Good.", True)
line(ELEX, "#face2#You know, Edelstein's gotten so dark and gloomy lately. This ought to lift the kids' spirits! Children deserve things like that.")
quiz(ELEX, ELEX_NPC, "#face2##h0#, what do you think the children of Edelstein need most these days?\r\n#L0##rPeace.#k#b#l\r\n#e#L1#Robots!#l\r\n#L2#Nothing.#l", 0, {})
line(ELEX, "#face2#Yes, yes! Edelstein's so unstable right now. We have to protect our kids from all the turmoil.", True)
line(ELEX, "#face2#The sight of beautiful flowers is a start, but I'm sure there's more we can do.")
line(ELEX, "#face2#You're helping the townspeople as a favor to the headmaster, right? Then go talk to #b#p2152003##k in front of the #bpolice station#k. ")
line(ELEX, "#face2#She's a policewoman, but she jumps at the sight of her own shadow.")
sm.completeQuest(parentID)
sm.dispose()
