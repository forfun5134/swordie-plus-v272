result = sm.claimRewardPoints(parentID)
if result.name() == "RECORDED":
    sm.sendSayOkay("Your Reward Points were earned. Enter the Cash Shop to credit them within 7 days.")
elif result.name() == "ALREADY_CLAIMED":
    sm.sendSayOkay("This boss reward has already been claimed in this world today.")
elif result.name() == "CAP_REACHED":
    sm.sendSayOkay("Credit your pending Reward Points in the Cash Shop, then claim this reward again.")
else:
    sm.sendSayOkay("This reward could not be claimed. Defeat the required boss, or reconnect and try again.")
