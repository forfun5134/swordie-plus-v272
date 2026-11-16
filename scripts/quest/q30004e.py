# [Root Abyss] Root Ruckus 2 - end
execfile("scripts/quest/_root_abyss.py")

girl("Did the portal work for you?")
you("#b(Looks like there's nothing wrong with the scroll.)")
girl("It's all clear now. I'm trapped in Root Abyss.")
sm.completeQuest(parentID)
sm.dispose()
