# 65509 [The Asura Crisis] A Wandering Swordsman - start (Princess Sakuno)
execfile("scripts/quest/_asura.py")

say(SAKUNO, "#h0#, I'm so happy you've come to help us.", True)
say(SAKUNO, "First, meet with #rKengo#k, the newest member of the #bSengoku Warriors#k.")
say(SAKUNO, "He was one who told us about Oda's base. He should be able to explain the situation better than I.")
sm.startQuest(parentID)
sm.dispose()
