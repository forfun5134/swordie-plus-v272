# [Silent Crusade] Starling's Rescue - start
execfile("scripts/quest/_silent_crusade.py")

say(STARLING_PAST, "My injuries aren't too bad, but I don't think I should be doing any acrobatics. Don't want to make anything worse. Help me out here.")
you(STARLING_PAST, "#b(She fooled me so many times before...but this is serious. Will she be okay?) How can I help?")
if ask(STARLING_PAST, "Just get rid of these monsters so I can rest up a bit. I'll be good to go in no time."):
    say(STARLING_PAST, "Sorry to foist this on you, but I'll be fighting fit soon enough.")
    sm.startQuest(parentID)
sm.dispose()
