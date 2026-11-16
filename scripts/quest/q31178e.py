# [Silent Crusade] Root of the Conspiracy - end
execfile("scripts/quest/_silent_crusade.py")

say(RHINNE, "Thankfully, it's not too late.")
you(RHINNE, "#bI've defeated Arkarium! Is everything going to be okay now?")
say(RHINNE, "Not quite. That wasn't the real Arkarium.")
say(RHINNE, "The real Arkarium ran to his hideout, the #rDimensional Schism#k. However, most of his power went into creating the Crack in Time... This is your best opportunity to strike at Arkarium before he gets his strength back!")
you(RHINNE, "#bHow can we get to the Dimensional Schism? ")
say(RHINNE, "You can reach the Dimensional Schism through the same #bCrack in Time#k that brought you here. Stop Arkarium from ever trying to free the Black Mage again!")
say(RHINNE, "Thanks for putting an end to Arkarium's scheme. The portal on my left will return you to the present.")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
