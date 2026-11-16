# [Verne Mine] Call from a Knight (23195) - start
execfile("scripts/quest/_verne_mine.py")

STROLLING_PATH = 310030000
TEN_BOOGIES = 2580045

line(TEN_BOOGIES, "#face0#Hey there, #h0#. I'm 10 Boogies. You know, with the Cygnus Knights.", True)
if ask(TEN_BOOGIES, "#face0#I notice you've been busy in Edelstein lately, and I was hoping you could spare a moment to chat with me."):
    sm.startQuest(parentID)
    line(TEN_BOOGIES, "#face0#Thanks. Swing by Edelstein Strolling Path 1. I'll be there.", True)
    sm.warp(STROLLING_PATH)
sm.dispose()
