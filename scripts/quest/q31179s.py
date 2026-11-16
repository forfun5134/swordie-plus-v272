# [Silent Crusade] The Last Report - start
execfile("scripts/quest/_silent_crusade.py")

say(BASTILLE_LEAFRE, "#h0#, I've been waiting for you. I would like to ask you about the past. I've been investigating our agents to see if anyone other than myself was influenced by #p2144010#. Fortunately, the other agents seem to be unaffected.")
you(BASTILLE_LEAFRE, "#bI'm glad I took down #p2144010#'s Clone.")
say(BASTILLE_LEAFRE, "I have to admit, I breathed my first sigh of relief in a long time when I heard about it. What I want to ask is, have we prevented #p2144010#'s plot from occurring?")
you(BASTILLE_LEAFRE, "#bI wish I could say that we had, but I don't think so. I believe #p2144010#'s true form is still out there. #p2144000# told me that the Crack in Time would let me into the Dimensional Schism.")
say(BASTILLE_LEAFRE, "We can't miss this opportunity! We have to strike now, #h0#! I know you could probably use some rest, but time is not on our side. You must go! I've prepared something that could help you, so please take it.")
say(BASTILLE_LEAFRE, "Take some time to prepare yourself, then talk to me again when you're ready.")
sm.startQuest(parentID)
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
