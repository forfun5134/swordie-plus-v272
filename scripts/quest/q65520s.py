# 65520 [The Asura Crisis] The Princess's Speech - start (Princess Sakuno): the generals ready the march.
# The speech itself plays after Haruaki's Yokai Advance run (enter_874000004), which completes this quest.
execfile("scripts/quest/_asura.py")

say(SHINGEN, "You heard the princess! Ready the cavalry!", True)
say(KENGO, "Haha, is it finally starting? This should be interesting.")
say(HARUAKI, "#h0#, I trust we can count on you to fight by our sides?")
me("Of course. I'll be right there beside you.", SAKUNO)
sm.startQuest(parentID)
sm.setQuestEx(ASURA_RECORD, "minigame", "1")  # opens Haruaki's Yokai Advance, 65521
sm.dispose()
