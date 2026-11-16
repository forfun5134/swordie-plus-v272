# A Haven weekly commission handed in (One-Eye): its ITEMS and EXP, one more toward the Request Reward.

sm.setSpeakerID(2155000)
if not sm.isComplete(parentID):
    sm.sendSayOkay("You still haven't completed the request. We really need this!")
else:
    for item, count in ITEMS:
        sm.consumeItem(item, count)
    sm.completeQuestNoCheck(parentID)
    sm.giveExp(EXP)
    fc = sm.getQRValue(39100, "FC")
    sm.setQRValue(39100, "FC", str((int(fc) if fc and fc.isdigit() else 0) + 1))
    sm.sendSayOkay("Heehee, nice work, Squishy! That's one more commission done.")
sm.dispose()
