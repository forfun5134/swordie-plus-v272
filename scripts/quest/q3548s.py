# [Temple of Time] Lost Temple Keeper - start
execfile("scripts/quest/_temple_keeper.py")

keeper("May the Goddess's blessing be with you. Welcome to the Temple of Time.")
you("#bWho... are you? Why are you here?#k")
keeper("Oh, uh... I... Could you help me out if you have the time?")
you("#bHmm, okay. What can I help you with?#k")
keeper("I'm a Guardian of Time, but I lost my way... Could you show me the way to the Three Doors?")
you("#b(This place is really easy to get around...) Just go left, you'll find the Three Doors.#k")
if askKeeper("Ah, I see. So keep going left..."):
    sm.startQuest(parentID)
sm.dispose()
