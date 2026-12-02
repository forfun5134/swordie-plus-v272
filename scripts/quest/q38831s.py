# 38831 [Heliseum] Commence Operation
PISTON = 3001149
PREDATORY_FOREST = 993167590

sm.setSpeakerType(4)
sm.setSpeakerID(PISTON)
sm.sendNext("We can't stop here! Our goal is within reach! Let's gather our strength and breach Heliseum Downtown!")
sm.sendSay("The operation is simple! Following our attack, the enemy troops retreated to the front of downtown! We'll drive them into the valley from there!")
sm.giveExp(1764)
sm.sendSay("Once we've driven them into the valley, Edea will handle the rest! You'll see she's not just a Supreme Commander, but a #rMagician with incredible combat prowess#k!")
if sm.sendAskAccept2("Now let's go! To Heliseum!"):
    sm.startQuest(parentID)
    sm.warp(PREDATORY_FOREST)
sm.dispose()
