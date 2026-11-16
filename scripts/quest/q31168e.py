# [Silent Crusade] Encounter With Lora - end
execfile("scripts/quest/_silent_crusade.py")

you(STARLING_PAST, "...!\r\n(You find Starling collapsed on the ground.)\r\n")
you(STARLING_PAST, "#bStarling! What happened? Are you okay?")
say(STARLING_PAST, "#h0#... I'm fine. Don't look at me like that. I entered the crack with Lora, but I ended up here, surrounded by those things. No big deal, until one of them got a lucky hit on me... Well, not very lucky for me, heh.")
say(STARLING_PAST, "Anyway, I'm glad you found me. I could use a breather.")
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
