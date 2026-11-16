# [Silent Crusade] To the Temple of Time - start
execfile("scripts/quest/_silent_crusade.py")

say(TAMIL, "That's better. Now, what can I do you for?\r\n")
you(TAMIL, "#b(Doesn't he look kind of like #p2082003#? Is Tamil Corba's great-great-great-granddad?)")
say(TAMIL, "What're you looking at me like that for?\r\n")
you(TAMIL, "#bCould you transform me into a dragon? I need to get to the Temple of Time.")
say(TAMIL, "Are you crazy? The Temple of Time is the Black Mage's turf! You won't get out of there alive!\r\n")
you(TAMIL, "#bMaybe not, but I need to get there. No matter what.")
if ask(TAMIL, "If you say so. Look, the monsters around here kind of have me trapped. Get rid of them for me, and I'll turn you into a dragon."):
    say(TAMIL, "Drive off 30 #b#o8220018# and 30 #b#o8220017#. Shouldn't take you too long, right?")
    sm.startQuest(parentID)
sm.dispose()
