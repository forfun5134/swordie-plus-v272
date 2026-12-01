# The right-hand portal of Fairy Forest Center leads to Guwaru.
if sm.getFieldID() == 930020000:
    if not sm.hasQuest(25649):
        sm.warpInstanceOut(300000000, 0)
    elif sm.hasInstanceProperty("guwaruVestigesSpawned"):
        if sm.hasMobsInField():
            sm.chat("Defeat Guwaru's Vestiges before continuing.")
        else:
            sm.setQRValue(25649, "vestiges", "clear")
            if sm.completeQuest(25649):
                sm.warpInstanceOut(930020001, 0)
