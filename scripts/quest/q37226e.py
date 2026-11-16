execfile("scripts/quest/_lethe_story.py")

say(KRIEL, "#face0#Are you here to challenge the spirit of Orbis Tower too? It seems like that swordsman is all anyone wants to talk about these days.", first=True)
say(KRIEL, "#face0#Sorry, I can't help you. I don't know where in the tower you can find him--only that he waits for challengers there.")
say(KRIEL, "#face0#Actually, there was another explorer who showed up recently. He might be able to help you.")
sm.completeQuest(parentID)
set_hints(("11", "h0"), ("12", "h1"), ("13", "h0"), ("14", "h0"), ("15", "h1"), ("16", "h1"))
sm.dispose()
