# 38851 [Heliseum] Breaking and Entering - end (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("Did you get to the workshop entrance? Was Victor inside?")
edea("...He wasn't there? So maybe he IS dead, then. Which, of course, leaves the question, 'Where are his creations still coming from?'")
sm.completeQuest(parentID)
sm.giveExp(1165963)
sm.dispose()
