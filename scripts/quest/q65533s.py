# 65533 [The Asura Crisis] Find the Princess - start (Tsuchimikado Haruaki): the generals set out after Sakuno.
# Also completes 65527 (the Yokai Advance side branch's last quest), which 65534 Oda's Awakening asks for.
execfile("scripts/quest/_asura.py")

if not ask(HARUAKI, "#h0#, are you ready? Princess Sakuno has set off for the enemy stronghold alone, and it's up to us to save her."):
    sm.dispose()
me("Yes, let's set out.")
sm.startQuest(parentID)
if not sm.hasQuestCompleted(THE_MANA_HEIST):
    sm.startQuestNoCheck(THE_MANA_HEIST)
    sm.completeQuestNoRewards(THE_MANA_HEIST)
sm.warp(FORT_GATE_SCENE, 0)
sm.dispose()
