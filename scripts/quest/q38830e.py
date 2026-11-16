# 38830 [Heliseum] Firepower Matters
PISTON = 3001149

sm.setSpeakerType(4)
sm.setSpeakerID(PISTON)
sm.sendNext("You did well! #bWe managed a direct hit against the main unit of the Specter army near Heliseum!#k")
sm.sendSay("The Specters suffered a heavy blow from the attack! The operation was a success!")
sm.completeQuest(parentID)
sm.giveExp(1865541)
sm.dispose()
