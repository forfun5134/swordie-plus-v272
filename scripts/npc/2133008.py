# Help characters who finished A Piece of Past before its return warp was restored.
if sm.getFieldID() == 930020001 and sm.hasQuestCompleted(25651):
    sm.warp(300000000, 0)
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
