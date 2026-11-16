# [Temple of Time] Lost Temple Keeper - end
execfile("scripts/quest/_temple_keeper.py")

keeper("Are you sure I just need to keep going left?")
you("#b(I'm not going to get out of taking them...) Yes. Take the portal on the left and you'll be in the Resting Spot of Memory. Once there, don't go down to the lower floor, but keep going left. You will eventually arrive at Memory Lane 1. Use the left portal in Memory Lane 1 and you will be at the Three Doors.#k")
keeper("Oooh! You really are a kind person. Thank you very much! I'll do my best to find my way around!")
sm.completeQuest(parentID)
sm.dispose()
