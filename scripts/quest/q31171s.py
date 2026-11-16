# [Silent Crusade] Maha's Request - start
execfile("scripts/quest/_silent_crusade.py")

say(MAHA, "I'm not sure it'll work, but I think if we seal Aran up in the frozen ice of Rien Island, we can slow down the curse.")
say(MAHA, "The problem is that my power is weakened, so I can't take my master there. I wish Master wasn't cursed... but I used up all my strength to protect her from the monsters.")
say(MAHA, "The monsters nearby probably have chunks of my polearm. I was really breaking up at the end there. Eliminate the monsters and collect #b30 #t4033080##k. That should be enough for me to toughen up and drag the master back to Rien Island.")
sm.startQuest(parentID)
sm.dispose()
