# [Verne Mine] Call from a Knight (23195) - end
execfile("scripts/quest/_verne_mine.py")

TEN_BOOGIES = 2580045

line(TEN_BOOGIES, "#face0#Oh, #h0#! You came!", True)
line(TEN_BOOGIES, "#face0#To tell you the truth, I was sent to keep an eye on things in Edelstein.")
line(TEN_BOOGIES, "#face0#I couldn't help but notice that you've been helping out a lot around here. It's actually pretty impressive.")
line(TEN_BOOGIES, "#face0#All the common folk of Edelstein, from the little children to the grandmas and grandpas, are doing what they can to stand against the Black Wings.")
line(TEN_BOOGIES, "#face0#I hope we can see a free Edelstein soon. The Cygnus Knights will sure do what we can, even if we don't have much we can spare.")
sm.completeQuest(parentID)
line(TEN_BOOGIES, "#face0#If we ever meet on the battlefield, know that you can count on me. That's all I wanted to say. Uh, see you next time!")
sm.dispose()
