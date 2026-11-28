# 65539 [The Asura Crisis] Crisis Averted - start (Tsuchimikado Haruaki): Sakuno is recovering in her quarters.
# The talk there is enter_874000051, which completes the quest (its end names no script).
execfile("scripts/quest/_asura.py")

say(HARUAKI, "Princess Sakuno is resting in her quarters.", True)
say(HARUAKI, "I'm sure she's eager to see you, #h0#. Why don't you pay her a visit?")
sm.startQuest(parentID)
sm.warp(SAKUNOS_CHAMBERS, 0)
sm.dispose()
