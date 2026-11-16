# [Root Abyss] World Tree in Danger - start
execfile("scripts/quest/_root_abyss.py")
EREVE = 130000000

girl("What happened? You disappeared all of sudden... I was worried.")
you("#b(You explain what happened with Vellum on the other side of the door.)")
you("#bI should let the Maple Alliance know. With their help, we should be able to find a way to break the seal.")
you("#bI'll head to Ereve right away. If anybody can figure out how to unseal the Root Abyss, it's Neinheart. He might even be mildly amused to see me alive!")
girl("Okay, I'll wait for you. Please hurry. There isn't much time left...")
you("#bDon't worry. I'll be back soon. I better head to Ereve right away.")
sm.startQuest(parentID)
sm.warp(EREVE)
sm.dispose()
