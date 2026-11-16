# Wall
# 2111011
# Home of the Missing Alchemist (261000001)
# Clears [Magatia's Secret] Clue if it is active.

clue = 3311

if sm.hasQuest(clue):
    response = sm.sendAskYesNo("Behind the throng of spider webs, there's a wall that seems to have something written on it. Perhaps you should take a closer look at the wall?")
    if response:
        sm.sendNext("The wall is covered in scribbles, but one phrase stands out above the rest.\r\n\r\n#bIt's in the form of a pendant...#k \r\n\r\nWhat does that mean?#k")
        sm.setQRValue(clue, "5", False)
else:
    sm.sendSayOkay("A throng of webs has accumulated around this part of the home.")
