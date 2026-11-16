# [Root Abyss] Root Ruckus 1 - start
execfile("scripts/quest/_root_abyss.py")
SECRET_SWAMP = 105010200

girl("There's something that LOOKS like an exit over there, but I can't get through for some reason.", NOT_CANCELLABLE)
girl("I've already tried that about a hundred times, but I can't get out.", NOT_CANCELLABLE)
girl("But maybe you could give it a try?", NOT_CANCELLABLE)
sm.startQuest(parentID)
npcSpeaker(MYSTERIOUS_GIRL, NOT_CANCELLABLE)
sm.sendPrev("Thank you! Just try any of the portals at either end.")
sm.warp(SECRET_SWAMP)
sm.dispose()
