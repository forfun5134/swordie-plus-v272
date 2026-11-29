# Challenger World (window 1799, Weekly/Seasonal Missions tab): the Weekly Progression Pass.
# GMS charges Maple Points here; this server sells the pass for Cash instead.
from net.swordie.ms.client.character.challenger import ChallengerMissions

account = chr.getAccount()
cash = max(0, account.getNxPrepaid()) + max(0, account.getNxCredit())
count = sm.sendAskNumber("You can buy #bWeekly Progression Passes#k for #b10,000 Cash#k each.\r\n\r\n"
                         "How many passes do you want to purchase?\r\n"
                         "#rMax Available: x1#k\r\n\r\n"
                         "Cash Owned: %d" % cash, 0, 0, 1)
if count and count > 0:
    sm.sendSayOkay(ChallengerMissions.buyWeeklyPass(chr))
else:
    sm.dispose()
