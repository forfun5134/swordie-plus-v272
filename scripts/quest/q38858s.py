# 38858 [Heliseum] The Final Battle - start (Edea, Downtown Black Market). The throne room is open: the fight with the
# story Magnus is in a private copy of the Tyrant's Throne (993167670, field/enter_993167670). Handed in to Edea.
execfile("scripts/quest/_heliseum_nova.py")

# The story throne is 993167670, after the castle's 1st-3rd floors (993167640/650/660) and with its own onUserEnter
# enter_993167670 in Map.wz. 993167509, used before, is another Tyrant's Throne whose fieldLimit allows movement
# skills only, so Magnus could only be hit with basic attacks.
THRONE = 993167670

if sm.hasQuest(parentID):
    if sm.sendAskYesNo("#b(Go to the Tyrant's Throne and face Magnus now?)#k"):
        sm.warpInstanceIn(THRONE, 0)
        sm.setInstanceTime(1800, 401040000)
else:
    edea("While you were gone, I managed to reassemble the k#bey to the throne room#k.")
    edea("Magnus should still be there, draining power from the\n#bOutrigger#k. Given how long he's been at it, I have to wonder if it isn't going well for him.")
    edea("That doesn't mean we have time to rest, though. If he absorbs all that power, we won't stand a chance. We'll hold off the Specters, so it's up to you to handle #rMagnus#k.")
    sm.startQuest(parentID)
    sm.warpInstanceIn(THRONE, 0)
    sm.setInstanceTime(1800, 401040000)
sm.dispose()
