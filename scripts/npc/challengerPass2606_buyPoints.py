# Challenger Pass (window 1800, button 1012): buy Challenger Pass Points.
# GMS charges Maple Points here (1,000 for 100 points); this server has no Maple Points, so it charges Cash, the
# same substitution the Weekly Progression Pass uses. Bought points are capped at 1,000 a week.
from net.swordie.ms.client.character.challenger import ChallengerPass

account = chr.getAccount()
cash = max(0, account.getNxPrepaid()) + max(0, account.getNxCredit())
points = sm.sendAskNumber("You can spend #b1,000 Cash#k to purchase #b#e100 Challenger Pass Points#k!\r\n\r\n"
                          "Enter how many #bChallenger Pass Points#k you want to purchase.\r\n"
                          "It must be a multiple of 100.\r\n\r\n"
                          "Cash Owned: %d" % cash, 0, 0, 1000)
if points and points > 0:
    sm.sendSayOkay(ChallengerPass.buyPoints(chr, points))
else:
    sm.dispose()
