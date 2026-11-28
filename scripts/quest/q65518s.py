# 65518 [The Asura Crisis] Heavy is the Head - start (Princess Sakuno): she takes the player somewhere quiet
execfile("scripts/quest/_asura.py")

say(SAKUNO, "Hello, #h0#. I wanted to talk with you.", True)
me("What is it, Your Majesty?", SAKUNO)
say(SAKUNO, "This place is too public. Let's speak somewhere more quiet.")
sm.startQuest(parentID)
sm.warp(CHERRY_GROVE_SCENE)
sm.dispose()
