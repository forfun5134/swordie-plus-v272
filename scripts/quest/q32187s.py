# 32187 [Riena Strait] Glacial Pace - start
NORA = 1510007

sm.setSpeakerID(NORA)
sm.sendNext("Golly, these commands are just a puzzle waiting to be solved! I'm not sure of it, but I'm willing to wager these are the same kinds of codes they use in Edelstein!")
sm.sendSay("These bad guys are looking for some kind of huuuge power source, and the currents under these glaciers will make for a super strong turbine. It just boils my britches to think of them hurting all these little animals for their own profit!")
if not sm.sendAskYesNo("Let's team up and find these no-goodnicks! Together we can do anything! Yeah!"):
    sm.dispose()
sm.startQuest(parentID)
sm.sendSayOkay("Okay. You can find the enemy's den at the northeast end! Good luck! \r\n\r\n#e#b(Sail to the Glacier Cutter Base.)#k")
sm.dispose()
