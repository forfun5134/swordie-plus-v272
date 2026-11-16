# 23005 Request from a Mascot - end
execfile("scripts/quest/_edelstein_resistance.py")

line(CHECKY, "#face1#Thanks for the help. I'd post them myself, but I'm...not permitted. #rTHEY#k don't want us communicating freely, but #rthey#k don't think of you, a kid, as a threat yet.\r\n", True)
quiz(CHECKY, CHECKY_NPC, "#face1#What do you think would happen if we couldn't exchange information?\r\n#b#L0#Well, what you don't know can't hurt you.#l\r\n#e#L1##rYou'd live life as a puppet without even realizing.#b#l\r\n#L2#I don't know.#l", 1,
     {0: "#face1#That's not true at all."})
line(CHECKY, "#face1#Precisely. Without free exchange of ideas, life in this town will become stagnant. We'll all become puppets. I can't let that happen!", True)
line(CHECKY, "#face1#So, did you finish helping everyone, like the headmaster suggested? ")
line(CHECKY, "#face1#Look around and double-check. If you've helped everyone, return to the\r\n#bheadmaster#k and let him know.")
sm.completeQuest(parentID)
sm.dispose()
