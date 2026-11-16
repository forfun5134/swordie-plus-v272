# 23002 Request from a Police Officer - end
execfile("scripts/quest/_edelstein_resistance.py")

line(BELLE, "#face6#You've eliminated the #o0150001#s! Very nice. Say, you didn't, er, see any bugs on the #o0150001#s, did you? No? Good, good. Now it'll be safe for the innocent folks of Edelstein to walk the streets again! Or, it would be, if not for the Bla--ah, never mind.", True)
quiz(BELLE, BELLE_NPC, "#face6#Um...roads are important, right? What's the most important part to you?\r\n#b#L0#How clean it is.#l\r\n#L1##rHow safe it is.#b#l\r\n#L2#How wide it is!#l", 1,
     {0: "#face6#Well, it's important to keep things clean and beautiful, but is that really the most important thing?"})
line(BELLE, "#face6#Yes, yes! If you feel unsafe walking down any road, then that road must be terrible! It's just like how we feel threatened when under strict surveillance...", True)
line(BELLE, "#face6#Since you're helping people, why don't you go talk to #bDoctor #p2152004##k?")
line(BELLE, "#face6#She's always so busy. I'm sure she could use some help.")
sm.completeQuest(parentID)
sm.dispose()
