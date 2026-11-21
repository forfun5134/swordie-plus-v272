# 38858 [Heliseum] The Final Battle - start (Edea, Downtown Black Market); the Magnus door leads to the throne
execfile("scripts/quest/_heliseum_nova.py")

edea("While you were gone, I managed to reassemble the k#bey to the throne room#k.")
edea("Magnus should still be there, draining power from the\n#bOutrigger#k. Given how long he's been at it, I have to wonder if it isn't going well for him.")
edea("That doesn't mean we have time to rest, though. If he absorbs all that power, we won't stand a chance. We'll hold off the Specters, so it's up to you to handle #rMagnus#k.")
sm.startQuest(parentID)
sm.dispose()
