# [Silent Crusade] Suspicious Energy - end
execfile("scripts/quest/_silent_crusade.py")

say(TAMIL, "...Back! BACK, FOUL MONSTER!\r\n")
you(TAMIL, "#bCalm down! I'm not a monster! I'm just here to learn how to transform into a dragon. Totally different thing.")
say(TAMIL, "...Huh? You're a person! Fascinating...")
say(TAMIL, "Give me a moment to catch my breath, okay? You scared the bejeezus out of me!")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
