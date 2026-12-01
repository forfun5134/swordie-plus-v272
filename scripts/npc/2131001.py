# Perzen. Restore the unlock and scroll for characters who finished under the old fallback.
if sm.hasQuestCompleted(25648) and not sm.hasQuestCompleted(25651):
    if not sm.hasItem(2430884):
        if sm.canHold(2430884, 1):
            sm.giveItem(2430884)
        else:
            sm.chat("Make room in your Use inventory.")
    if sm.getQRValueByKey(25648, "not") != "1":
        sm.setQRValue(25648, "not", "1")
    if sm.hasQuest(25649):
        if sm.sendNext("#L0##m930020000##l") == 0:
            sm.setNextInstanceProperty("guwaruEncounter", True)
            sm.warpInstanceIn(930020000, 0)
    elif sm.hasQuestCompleted(25649):
        if sm.sendNext("#L0##m930020001##l") == 0:
            sm.warp(930020001, 0)
else:
    line = sm.getRandomNpcDefaultLine(parentID)
    if line is not None:
        sm.sendSayOkay(line)
