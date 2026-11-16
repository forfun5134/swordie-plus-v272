# 38853 [Heliseum] Three Keys - end (Edea)
execfile("scripts/quest/_heliseum_nova.py")

edea("Well... the plan WAS to go kick Magnus off the throne straight away, but we'll have to postpone that. ")
edea("First we'll need to take care of this Velderoth situation.")
sm.completeQuest(parentID)
sm.giveExp(1197055)
sm.dispose()
