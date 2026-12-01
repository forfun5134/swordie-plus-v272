# Challenger Pass (window 1800, button 1012): buy Challenger Pass Points.
from net.swordie.ms.client.character.challenger import ChallengerPass

cap = ChallengerPass.buyPointsWeeklyCap(chr)
if cap < 100:
    sm.sendSayOkay("Buying Challenger Pass Points is unavailable right now.")
    sm.dispose()
else:
    price = ChallengerPass.buyPointsPrice(chr)
    account = chr.getAccount()
    cash = max(0, account.getNxPrepaid()) + max(0, account.getNxCredit())
    if price <= 0:
        lead = "You can claim #b#e100 Challenger Pass Points#k for #bfree#k!"
        action = "claim"
    else:
        lead = "You can spend #b%s Cash#k to purchase #b#e100 Challenger Pass Points#k!" % "{:,}".format(price)
        action = "purchase"
    points = sm.sendAskNumber("%s\r\n\r\n"
                              "Enter how many #bChallenger Pass Points#k you want to %s.\r\n"
                              "It must be a multiple of 100 (up to %s a week).\r\n\r\n"
                              "Cash Owned: %d" % (lead, action, "{:,}".format(cap), cash), 0, 0, cap)
    if points and points > 0:
        sm.sendSayOkay(ChallengerPass.buyPoints(chr, points))
    else:
        sm.dispose()
