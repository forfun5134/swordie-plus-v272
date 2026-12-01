# Piece of Memory (2431554), [Twilight Perion] Piece of Memory (31913): a peek at the creator of the dream world -
# the Wightmare (9100043) appears and has to be defeated.
if sm.hasQuest(31913) and not sm.hasQuestCompleted(31915):
    if chr.getField().getInfo().isTown():
        sm.chat("Use the Piece of Memory outside of town.")
    else:
        if not sm.hasQuest(31915):
            # Set the mission's Quest.wz prerequisite before spawning Wightmare.
            if sm.getQRValue(31950) != "a":
                sm.createQuestWithQRValue(31950, "a", True)
            sm.startQuestIfAble(31915)
        if (sm.hasQuest(31915) and not sm.isComplete(31915)
                and not sm.hasMobsInField(sm.getFieldID(), 9100043)):
            pos = chr.getPosition()
            sm.spawnMob(9100043, pos.getX() + 200, pos.getY(), False)
            sm.chat("The Piece of Memory shows you the creator of the dream world... a Wightmare appears!")
else:
    sm.chat("The Piece of Memory is quiet.")
sm.dispose()
