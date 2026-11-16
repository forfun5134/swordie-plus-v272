# 38857 [Heliseum] Velderoth the Traitor - start (Edea, Downtown Black Market). Velderoth waits in the middle of the
# castle's 3rd floor, in a private copy of it (993167660, field/enter_993167660). Handed in to Edea.
execfile("scripts/quest/_heliseum_nova.py")

THIRD_FLOOR = 993167660

if sm.hasQuest(parentID):
    if sm.sendAskYesNo("#b(Go to the 3rd floor of the Tyrant's Castle and face Velderoth now?)#k"):
        sm.warpInstanceIn(THIRD_FLOOR, 0)
        sm.setInstanceTime(1800, 401040000)
else:
    edea("Before going after Magnus, you'll need to take care of\n#rVelderoth#k. Otherwise, they'll work together and you'll end up like Piston.")
    if askEdea("#rVelderoth#k is stationed at the #bcenter of the castle's 3rd floor#k. It's near to the throne room. Please take care of him."):
        sm.startQuest(parentID)
        sm.warpInstanceIn(THIRD_FLOOR, 0)
        sm.setInstanceTime(1800, 401040000)
sm.dispose()
