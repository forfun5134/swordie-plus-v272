# [Silent Crusade] Fallen Hero - start
execfile("scripts/quest/_silent_crusade.py")

say(MAHA, "Hey, over here!")
you(MAHA, "#bWhat's happening?! Huh? Is this Aran?!")
say(MAHA, "You know my master? You seem like an outsider, but I don't think you're up to no good.")
say(MAHA, "I'm the Spirit of the Polearm, #p2144005#. Me and my buddy over there beat up the Black Mage and imprisoned him behind a powerful Seal. Unfortunately, that old jerk got off a powerful curse right before the heroes locked him up. That's why the master's out cold right now.")
say(MAHA, "Aran may never wake up after a curse like that. I need to get the master somewhere safe before some monster decides they're ready for a snack. As you can imagine, I'm not much use when it comes to moving unconscious people, especially lunkheads like this. You wanna help out?")
you(MAHA, "#b(...What? I thought Arkarium went back to before the Black Mage was sealed, but this definitely happened afterwards. Anyway, Maha needs help.)")
sm.startQuest(parentID)
if sm.hasQuest(parentID):
    sm.completeQuest(parentID)
sm.dispose()
