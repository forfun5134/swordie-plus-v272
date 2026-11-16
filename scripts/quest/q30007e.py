# [Root Abyss] World Tree in Danger - end
execfile("scripts/quest/_root_abyss.py")

neinheart("You're alive! I find that slightly amusing. Did you investigate the area we spoke of?")
neinheart("#b(You tell Neinheart what happened in the Root Abyss.)", PLAYER_SPEAKS)
neinheart("If what you say is not an injury-induced hallucination, this sounds like a problem. I am certainly excited to hear that the World Tree has finally been located, but it seems to be in a rather precarious situation.")
neinheart("I had that figured out already, thank you very much. I need a moment to think. Leave me.")
sm.completeQuest(parentID)
sm.dispose()
