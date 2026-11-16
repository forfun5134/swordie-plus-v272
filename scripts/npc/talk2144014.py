# Mercedes (2144014) | Leafre of Past: the Essence of Afrien heals her (Ruler of the Elves)
execfile("scripts/quest/_silent_crusade.py")

ESSENCE_OF_AFRIEN = 4033082
RULER_OF_THE_ELVES = 31174
MERCEDES_HEALED = 31186

if sm.hasQuest(RULER_OF_THE_ELVES) and sm.hasItem(ESSENCE_OF_AFRIEN):
    sm.createQuestWithQRValue(MERCEDES_HEALED, "1")
    if sm.completeQuest(RULER_OF_THE_ELVES):
        sm.consumeItem(ESSENCE_OF_AFRIEN)
        sm.systemMessage("Mercedes seems to be healing.")
        say(MERCEDES, "#b(A radiant light poured over Mercedes and the color returned to her face.)", 3)
        sayAs(MERCEDES, AFRIEN, "The heroes are secure, thanks to you. But one thing bothers me...")
sm.dispose()
