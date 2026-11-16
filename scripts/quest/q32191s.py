# 32191 [Riena Strait] Back to Base 5 - start
NORA = 1510007

sm.setSpeakerID(NORA)
sm.sendNext("I guess we've gotten this glacier disaster under control now! There's nothing better than a better world, is there?")
if not sm.sendAskYesNo("Anyways, thanks to you, they've fled, and the Riena Strait is peaceful again. Thank you so much. Since we're done here, let's head back to the Glacial Observatory."):
    sm.dispose()
sm.startQuest(parentID)
sm.sendSayOkay("The only thing left is to tell that bearded penguin hunk that everything's okie-silly-dilly-dokie!\r\n\r\n#e#b(Talk to Putan at the Glacial Observatory.)#k")
sm.dispose()
