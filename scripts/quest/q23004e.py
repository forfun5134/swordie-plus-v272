# 23004 Request from a Streetsweeper - end
execfile("scripts/quest/_edelstein_resistance.py")

line(BRIGHTON, "#face7#You picked up the trash! I'm sure the outskirts simply sparkle now! I wish I could've done it myself, but circumstances being what they are...", True)
quiz(BRIGHTON, BRIGHTON_NPC, "#face7#Anyway, what do you think is the first thing we should eliminate from Edelstein, if we had the power?\r\n#b#L0#Trash.#l\r\n#e#L1#Useless, old fliers.#l\r\n#L2##rRestrictions on our freedom...#k#l", 2,
     {0: "#face7#Yes, it's important to keep the town clean, but I can do that easily, as long as I have the freedom to do so..."})
line(BRIGHTON, "#face7#You are absolutely correct, but watch your volume. If someone overhears, you'll be in a lot of trouble.", True)
line(BRIGHTON, "#face7#Anyway, you said you were going around town helping others, right? Have you talked to #b#p2152005#, the guy in the bear suit#k handing out fliers?")
line(BRIGHTON, "#face7##p2152005# needed help with something. Why don't you go over there and talk to him?")
sm.completeQuest(parentID)
sm.dispose()
