# Find the Key (36947, Aran), end - Loha (2131003). With the 5 Wooden Keys back from the Thief Boars she finds the
# Storage Key (4037301): Seal Stone of the Past (36946) is handed in with it, 36947 can only be taken without it
# (Check.img), and Act.img gives nothing, so it came from this script.
KEY = 4037301
if sm.hasQuest(parentID):
    if not sm.canHold(KEY):
        sm.setSpeakerID(2131003)
        sm.sendSayOkay("Please make some room in your Etc inventory first.")
    elif sm.questEndDialogue(parentID, 2131003):
        if not sm.hasItem(KEY):
            sm.giveItem(KEY)
    else:
        sm.questStopDialogue(parentID, 1, 2131003)
sm.dispose()
