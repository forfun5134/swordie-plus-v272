# 32190 [Riena Strait] Saving the Glacier 3 - start
NORA = 1510007

sm.setSpeakerID(NORA)
if not sm.sendAskYesNo("I heard some kind of explosion. They must be on to us! It's time to duke it out."):
    sm.dispose()
sm.startQuest(parentID)
sm.sendSayOkay("Be careful. It's gonna be tough! \r\n\r\n#e#b(Enter the Glacier Cutter and face the #rDemolishizer#b.)#k")
sm.dispose()
