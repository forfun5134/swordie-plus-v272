# [Silent Crusade] Stranger at the Gate - start
execfile("scripts/quest/_silent_crusade.py")

STRANGE_PATH = 993217310

boxSay(STARLING_EXCAVATION, "I knew you'd come! You're slightly late though. ")
boxYou("#b(I shouldn't have come... She's such a weirdo.) What else did you want to tell me? ", 2)
boxSay(STARLING_EXCAVATION, "I heard from #bShawn#k at the excavation site that a strange crack was discovered near here.")
boxSay(STARLING_EXCAVATION, "The monsters of the Excavation Site have become more violent lately for some reason, and have been attacking people. I think this is related to that crack. ")
boxYou("#bYou may be right. I also have a bad feeling about this...")
if boxAsk(STARLING_EXCAVATION, "Aren't you curious about the crack? Shawn told me how to get there. If we go together, we should arrive there without getting lost. What do you think? "):
    boxSay(STARLING_EXCAVATION, " All right, let's go!")
    sm.warp(STRANGE_PATH)
sm.dispose()
