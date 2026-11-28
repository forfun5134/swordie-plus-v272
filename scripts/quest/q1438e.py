# 1438 Chiefs of El Nath - Rene gives a Bowman the 3rd job: a Hunter becomes a Ranger, a Crossbowman a Sniper. The
# job advancement also completes Veteran Adventurer (29902) with its medal.
RENE = 2020010
HUNTER = 310
CROSSBOWMAN = 320

job = chr.getJob()
if job not in (HUNTER, CROSSBOWMAN):
    sm.dispose()
sm.setSpeakerType(4)
sm.setSpeakerID(RENE)
sm.sendNext("Those eyes... Athena Pierce must have sent you. It's a pleasure to meet you, #h0#.")
sm.sendSay("Ossyria is a dangerous land, filled with powerful enemies. I promise you, it's unlike anything you've encountered on Victoria Island. Whatever you were back home, here, they'd consider you a rookie.")
if job == HUNTER:
    sm.sendSay("But those eyes say you're destined to be more than a Hunter.\r\nI can see now why Athena Pierce sent you to me. I'll tell you everything I know about the way of the Ranger.")
else:
    sm.sendSay("But those eyes say you're destined to be more than a Crossbowman.\r\nI can see now why Athena Pierce sent you to me. I'll tell you everything I know about the way of the Sniper.")
if sm.completeQuest(parentID):
    sm.jobAdvance(job + 1)
    if job == HUNTER:
        sm.sendSay("Rangers need not only agility, but meticulousness. Concentrate on the subtle sensation of aiming a nocked and drawn arrow. Work on your attention to detail, and you'll become a crack shot.")
    sm.sendPrev("Keep moving forward.")
sm.dispose()
